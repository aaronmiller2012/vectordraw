package com.vectordraw.core;

import static com.vectordraw.core.Document.*;
import static com.vectordraw.core.Geometry.*;

/** Screen-sized handle layout in world units; a gesture is an immutable similarity transaction. */
public final class ObjectHandles {
    private ObjectHandles() {}
    private static final V ZERO=new V(0,0);
    public static final class Frame {
        public final V center;
        private final double hx,hy,gap;
        public Frame(Bounds b,V offset,double minHalf,double gap){
            if(!Double.isFinite(minHalf)||minHalf<=0||!Double.isFinite(gap)||gap<=0)throw new IllegalArgumentException("Invalid handle size");
            center=new V((b.minX+b.maxX)/2,(b.minY+b.maxY)/2).add(offset);
            hx=Math.max(minHalf,(b.maxX-b.minX)/2);hy=Math.max(minHalf,(b.maxY-b.minY)/2);this.gap=gap;
        }
        public V corner(int k){if(k<0||k>3)throw new IllegalArgumentException("Invalid corner");return new V(center.x+(k==0||k==3?-hx:hx),center.y+(k<2?-hy:hy));}
        public V rotation(){return new V(center.x,center.y-hy-gap);}
        public V top(){return new V(center.x,center.y-hy);}
        public int hit(V p,double radius){int best=-1;double dist=radius;for(int i=0;i<5;i++){double d=p.distance(i==4?rotation():corner(i));if(d<=dist){dist=d;best=i;}}return best;}
    }
    public static final class Preview {
        public final V pivot; public final double factor,degrees;
        Preview(V pivot,double factor,double degrees){this.pivot=pivot;this.factor=factor;this.degrees=degrees;}
        public V map(V p){return ObjectEditing.map(p,pivot,degrees,factor,ZERO);}
    }
    public static final class Drag {
        private final Document base;private final int layer,shape,handle;private final V offset,start;public final Frame frame;
        private Drag(Document d,SelectionState s,Frame f,int h,V start){base=d;layer=s.layer();shape=s.shape();offset=s.offset();frame=f;handle=h;this.start=start;}
        public Preview preview(V current){return ObjectHandles.preview(frame,handle,start,current);}
        public Document finish(Document current,V end){if(current!=base)throw new IllegalStateException("Drawing changed during object transform");Preview p=preview(end);return ObjectEditing.transform(base,layer,shape,p.pivot.sub(offset),p.degrees,p.factor,ZERO,false);}
    }
    /** Handle k of frame dragged from start to current. Preserves grab offset: a touch anywhere in the target must not jump. */
    static Preview preview(Frame frame,int handle,V start,V current){
        V anchor=(handle==4?frame.rotation():frame.corner(handle)).sub(frame.center);
        V v=anchor.add(current.sub(start));double factor=1,degrees=0;
        if(handle==4){if(v.distance(ZERO)>1e-9)degrees=Math.toDegrees(Math.atan2(v.y,v.x)-Math.atan2(anchor.y,anchor.x));}
        else factor=Math.max(.01,Math.min(100,(v.x*anchor.x+v.y*anchor.y)/(anchor.x*anchor.x+anchor.y*anchor.y)));
        return new Preview(frame.center,factor,degrees);
    }
    public static Drag begin(Document d,SelectionState s,V start,double minHalf,double gap,double radius){
        if(!s.valid(d)||ToolSettings.blocked(d.layers.get(s.layer()),true)!=null)return null;
        Frame f=new Frame(d.layers.get(s.layer()).shapes.get(s.shape()).bounds(),s.offset(),minHalf,gap);int h=f.hit(start,radius);return h<0?null:new Drag(d,s,f,h,start);
    }
}
