package com.vectordraw.app;

import android.graphics.Path;
import android.graphics.Canvas;
import android.graphics.Paint;
import java.util.*;
import com.vectordraw.core.Document;
import com.vectordraw.core.Document.Shape;
import com.vectordraw.core.Document.Layer;
import com.vectordraw.core.ViewportIndex;
import com.vectordraw.core.Geometry.Bounds;
import com.vectordraw.core.Geometry.V;

/** Canvas-thread-only bounded cache. Keys retain immutable shapes, never mutable preview state.
 * Screen-space paths are invalidated on any mapping change; bounds survive pan/zoom.
 */
final class ViewportCache {
    private final com.vectordraw.core.HardwareProfile profile;
    ViewportCache(){this(com.vectordraw.core.HardwareProfile.FULL);}
    ViewportCache(com.vectordraw.core.HardwareProfile profile){this.profile=profile;}
    private final LinkedHashMap<Shape, Bounds> bounds = new LinkedHashMap<>(64,.75f,true);
    private final LinkedHashMap<Key, Path> paths = new LinkedHashMap<>(64,.75f,true);
    private int segments,boundSegments,localSegments;
    private static final V ZERO=new V(0,0);
    private final LinkedHashMap<Shape,Local> local=new LinkedHashMap<>(64,.75f,true);
    private static final class Local { final Path path;final double x,y; Local(Path p,double x,double y){path=p;this.x=x;this.y=y;} }
    /** Use document-relative paths for ordinary fills/strokes, only within a conservative float error budget.
     * Large/extreme views and gradients use the original double-to-screen mapping. */
    boolean drawLocal(Canvas canvas,Shape s,V offset,double x0,double y0,double z,Paint paint){
        if(s.gradient!=null||s.segmentCount>4096||!Double.isFinite(z)||z<=0)return false;
        Bounds b=bounds(s);double ox=b.minX,oy=b.minY;
        double tx=(ox+offset.x)*z+x0,ty=(oy+offset.y)*z+y0;
        double extent=Math.max(b.maxX-ox,b.maxY-oy)+s.width;
        if(!com.vectordraw.core.RenderPrecision.localSafe(extent,tx,ty,z))return false;
        Local q=local.get(s);
        if(q==null){while(!local.isEmpty()&&(local.size()>=profile.entries||localSegments+s.segmentCount>profile.pathSegments)){Shape first=local.keySet().iterator().next();localSegments-=first.segmentCount;local.remove(first);}q=new Local(VectorRenderer.path(s,ZERO,-ox,-oy,1),ox,oy);local.put(s,q);localSegments+=s.segmentCount;}
        int save=canvas.save();try{canvas.translate((float)tx,(float)ty);canvas.scale((float)z,(float)z);VectorRenderer.paintPath(canvas,s,ZERO,-q.x,-q.y,1,paint,q.path);}finally{canvas.restoreToCount(save);}return true;
    }
    // Keep indices only for the current render snapshot, not undo history.
    private final Layer[] indexedLayers=new Layer[32];
    private final ViewportIndex[] indices=new ViewportIndex[32];
    void beginFrame(Document doc){
        for(int i=0;i<indices.length;i++){
            Layer next=!doc.repeat&&i<doc.layers.size()?doc.layers.get(i):null;
            if(indexedLayers[i]!=next){indexedLayers[i]=next;indices[i]=null;}
        }
    }
    BitSet visibleShapes(int layer,double left,double top,double right,double bottom){
        if(indices[layer]==null)indices[layer]=new ViewportIndex(indexedLayers[layer].shapes);
        return indices[layer].query(left,top,right,bottom);
    }
    private double x, y, scale;
    Bounds bounds(Shape shape) {
        Bounds b = bounds.get(shape);
        if (b == null) {
            b=shape.bounds();if(shape.segmentCount>4096)return b;
            while(!bounds.isEmpty()&&(bounds.size()>=profile.entries*4||boundSegments+shape.segmentCount>profile.boundsSegments)){
                Shape eldest=bounds.keySet().iterator().next();boundSegments-=eldest.segmentCount;bounds.remove(eldest);
            }
            bounds.put(shape,b);boundSegments+=shape.segmentCount;
        }
        return b;
    }
    Path path(Shape shape, V offset, double x, double y, double scale) {
        if (this.x != x || this.y != y || this.scale != scale) {
            paths.clear(); segments=0; this.x=x; this.y=y; this.scale=scale;
        }
        if (shape.segmentCount>4096) return VectorRenderer.path(shape,offset,x,y,scale);
        Key key = new Key(shape,offset); Path p=paths.get(key);
        if(p!=null) return p;
        p=VectorRenderer.path(shape,offset,x,y,scale);
        while (!paths.isEmpty() && (paths.size()>=profile.entries || segments+shape.segmentCount>profile.pathSegments)) {
            Key eldest=paths.keySet().iterator().next(); segments-=eldest.shape.segmentCount; paths.remove(eldest);
        }
        paths.put(key,p); segments+=shape.segmentCount; return p;
    }
    void clear() { paths.clear(); bounds.clear(); local.clear(); Arrays.fill(indexedLayers,null);Arrays.fill(indices,null);segments=boundSegments=localSegments=0; }
    private static final class Key {
        final Shape shape; final long x,y;
        Key(Shape shape,V o){this.shape=shape;x=Double.doubleToLongBits(o.x);y=Double.doubleToLongBits(o.y);}
        @Override public int hashCode(){return 31*(31*System.identityHashCode(shape)+Long.hashCode(x))+Long.hashCode(y);}
        @Override public boolean equals(Object other){if(!(other instanceof Key))return false;Key k=(Key)other;return shape==k.shape&&x==k.x&&y==k.y;}
    }
}
