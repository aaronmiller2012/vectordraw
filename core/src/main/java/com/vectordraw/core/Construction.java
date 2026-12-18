package com.vectordraw.core;

import java.io.*;
import java.util.*;
import static com.vectordraw.core.Geometry.*;
import static com.vectordraw.core.Document.*;

/** Project-local construction folders, independent of painted/exported layers. */
public final class Construction {
    public static final class Folder {
        public final String name; public final List<Shape> paths; public final boolean visible;
        public Folder(String name,List<Shape> paths,boolean visible){if(name==null||name.trim().isEmpty()||name.length()>100||paths.isEmpty()||paths.size()>MAX_OBJECTS)throw new IllegalArgumentException("Invalid construction folder");this.name=name;List<Shape> flat=new ArrayList<>();for(Shape s:paths){if(!s.compound())flat.add(s.plain());else for(Contour t:s.contours)flat.add(new Shape(t.curves,t.closed,s.stroke,0,s.width));if(flat.size()>MAX_OBJECTS)throw new IllegalArgumentException("Too many construction contours");}this.paths=Collections.unmodifiableList(flat);this.visible=visible;}
    }
    public final int geometrySegments; public final List<Folder> folders; public final V pivot; public final int color; public final double thickness; public final boolean visible; public final Transform last;
    public Construction(){this(Collections.emptyList(),null,0x99499aab,1.5,true,null);}
    private Construction(List<Folder> folders,V pivot,int color,double thickness,boolean visible,Transform last){if(folders.size()>32||!Double.isFinite(thickness)||thickness<.25||thickness>8)throw new IllegalArgumentException("Construction limits");int count=0;for(Folder f:folders)for(Shape s:f.paths){count+=s.curves.size();if(count>MAX_SEGMENTS)throw new IllegalArgumentException("Construction segment limit");}this.geometrySegments=count;this.folders=Collections.unmodifiableList(new ArrayList<>(folders));this.pivot=pivot;this.color=color;this.thickness=thickness;this.visible=visible;this.last=last;}
    public Construction add(String name,List<Shape> paths){List<Folder> q=new ArrayList<>(folders);q.add(new Folder(name,paths,true));return new Construction(q,pivot,color,thickness,visible,last);}
    public Construction folder(int i,boolean remove){List<Folder> q=new ArrayList<>(folders);Folder f=q.get(i);if(remove)q.remove(i);else q.set(i,new Folder(f.name,f.paths,!f.visible));return new Construction(q,pivot,color,thickness,visible,last);}
    public Construction rename(int i,String name){List<Folder> q=new ArrayList<>(folders);Folder f=q.get(i);q.set(i,new Folder(name,f.paths,f.visible));return new Construction(q,pivot,color,thickness,visible,last);}
    public Construction pivot(V p){return new Construction(folders,p,color,thickness,visible,last);}
    public Construction style(int c,double w,boolean show){return new Construction(folders,pivot,c,w,show,last);}
    public Construction last(Transform t){return new Construction(folders,pivot,color,thickness,visible,t);}
    /** A fixed world-space transform, reusable on subsequent copies. */
    public static final class Transform {
        public final V pivot,shift; public final double angle,scale; public final boolean flipX,flipY;
        public Transform(V p,V s,double a,double k,boolean fx,boolean fy){if(!Double.isFinite(a)||!Double.isFinite(k)||k<.001||k>1000)throw new IllegalArgumentException("Invalid transform");pivot=p;shift=s;angle=a%360;scale=k;flipX=fx;flipY=fy;}
        public Document apply(Document d,int layer,boolean copy){Layer l=d.layers.get(layer);if(l.locked||!l.visible||l.shapes.isEmpty())throw new IllegalStateException("Select editable artwork");Document next=copy?LayerOps.duplicate(d,layer):d;return LayerOps.transform(next,copy?layer+1:layer,pivot,angle,shift,scale,flipX,flipY).construction(d.construction.last(this));}
        /**
         * The same transform for artwork drawn at offset o, such as a repeat copy: maps p to map(p+o)-o. Translation commutes with
         * the linear part, so only the pivot moves. Points picked on a copy define the transform in document space; this expresses it
         * in the source coordinates where the repeat stores its artwork.
         */
        public Transform shifted(V o){return new Transform(pivot.sub(o),shift,angle,scale,flipX,flipY);}
        public V map(V p){V q=p.sub(pivot);return Outline.transform(pivot.add(new V(q.x*scale*(flipX?-1:1),q.y*scale*(flipY?-1:1))),pivot,angle,shift);}
    }
    public static Transform align(V a,V b,V c,V d,boolean resize){double old=a.distance(b),now=c.distance(d);if(old<1e-8||now<1e-8)throw new IllegalArgumentException("Distinct alignment points required");if(!resize&&Math.abs(old-now)>1e-7*Math.max(1,old))throw new IllegalArgumentException("Point distances differ; enable scaling");V u=b.sub(a),v=d.sub(c);return new Transform(a,c.sub(a),Math.toDegrees(Math.atan2(u.x*v.y-u.y*v.x,u.x*v.x+u.y*v.y)),resize?now/old:1,false,false);}
    /** Reflection across the infinite line through a and b. */
    public static Transform mirror(V a,V b){if(a.distance(b)<1e-8)throw new IllegalArgumentException("Distinct mirror points required");return new Transform(a,new V(0,0),2*Math.toDegrees(Math.atan2(b.y-a.y,b.x-a.x)),1,false,true);}
    /** Join two open paths in the closest endpoint orientation. Preserve interior cubics. */
    public static Shape join(Shape a,Shape b,double tolerance){if(a.closed||b.closed||!Double.isFinite(tolerance)||tolerance<0||tolerance>10)throw new IllegalArgumentException("Join two open paths with a valid tolerance");if(a.stroke!=b.stroke||a.fill!=b.fill||a.width!=b.width)throw new IllegalArgumentException("Paths must have identical paint and width");List<Cubic> x=null,y=null;double best=Double.POSITIVE_INFINITY;for(int i=0;i<2;i++)for(int j=0;j<2;j++){List<Cubic> p=oriented(a,i==1),q=oriented(b,j==1);double gap=p.get(p.size()-1).d.distance(q.get(0).a);if(gap<best){best=gap;x=p;y=q;}}if(best>tolerance)throw new IllegalArgumentException("Endpoints outside join tolerance");V end=x.get(x.size()-1).d;Cubic first=y.get(0);V delta=end.sub(first.a);y.set(0,new Cubic(end,first.b.add(delta),first.c,first.d));x.addAll(y);return new Shape(x,false,a.stroke,0,a.width);}
    /** Optional G1 join: preserve endpoints and handle lengths, adjust only the two seam handles. */
    public static Shape joinSmooth(Shape a,Shape b,double tolerance){
        Shape joined=join(a,b,tolerance);List<Cubic> q=new ArrayList<>(joined.curves);int i=a.curves.size()-1;
        Cubic left=q.get(i),right=q.get(i+1);V seam=left.d;
        V u=seam.sub(left.c),v=right.b.sub(seam);double lu=Math.hypot(u.x,u.y),lv=Math.hypot(v.x,v.y);
        if(lu<1e-8||lv<1e-8)throw new IllegalArgumentException("Zero-length tangent; use a corner join");
        V direction=u.mul(1/lu).add(v.mul(1/lv));double len=Math.hypot(direction.x,direction.y);
        if(len<1e-6)throw new IllegalArgumentException("Opposing tangents; use a corner join");
        direction=direction.mul(1/len);q.set(i,left.point(2,seam.sub(direction.mul(lu))));q.set(i+1,right.point(1,seam.add(direction.mul(lv))));
        return new Shape(q,false,joined.stroke,0,joined.width);
    }
    private static List<Cubic> oriented(Shape s,boolean reverse){List<Cubic> q=new ArrayList<>(s.curves);if(reverse){Collections.reverse(q);for(int i=0;i<q.size();i++)q.set(i,q.get(i).reverse());}return q;}
    public static Document join(Document d,int layer,int a,int b,double tolerance){return join(d,layer,a,b,tolerance,false);}
    public static Document join(Document d,int layer,int a,int b,double tolerance,boolean smooth){if(a==b)throw new IllegalArgumentException("Choose two different paths");Layer l=d.layers.get(layer);if(l.locked||!l.visible)throw new IllegalStateException("Layer unavailable");Shape s=smooth?joinSmooth(l.shapes.get(a),l.shapes.get(b),tolerance):join(l.shapes.get(a),l.shapes.get(b),tolerance);List<Shape> q=new ArrayList<>(l.shapes);q.set(Math.min(a,b),s);q.remove(Math.max(a,b));return d.layer(layer,l.shapes(q));}
    private static void point(DataOutputStream o,V p)throws IOException{o.writeDouble(p.x);o.writeDouble(p.y);}
    private static V point(DataInputStream i)throws IOException{return new V(i.readDouble(),i.readDouble());}
    void write(DataOutputStream o)throws IOException{o.writeBoolean(pivot!=null);if(pivot!=null)point(o,pivot);o.writeInt(color);o.writeDouble(thickness);o.writeBoolean(visible);o.writeBoolean(last!=null);if(last!=null){point(o,last.pivot);point(o,last.shift);o.writeDouble(last.angle);o.writeDouble(last.scale);o.writeBoolean(last.flipX);o.writeBoolean(last.flipY);}o.writeInt(folders.size());for(Folder f:folders){o.writeUTF(f.name);o.writeBoolean(f.visible);o.writeInt(f.paths.size());for(Shape s:f.paths){o.writeBoolean(s.closed);o.writeInt(s.curves.size());for(Cubic c:s.curves){point(o,c.a);point(o,c.b);point(o,c.c);point(o,c.d);}}}}
    static Construction read(DataInputStream i)throws IOException{V pivot=i.readBoolean()?point(i):null;int color=i.readInt();double width=i.readDouble();boolean visible=i.readBoolean();Transform last=i.readBoolean()?new Transform(point(i),point(i),i.readDouble(),i.readDouble(),i.readBoolean(),i.readBoolean()):null;int n=i.readInt(),remaining=MAX_SEGMENTS;if(n<0||n>32)throw new IOException("Invalid construction folders");List<Folder> fs=new ArrayList<>();for(int j=0;j<n;j++){String name=i.readUTF();boolean show=i.readBoolean();int m=i.readInt();if(m<1||m>MAX_OBJECTS||m>remaining)throw new IOException("Invalid construction paths");List<Shape> paths=new ArrayList<>();for(int k=0;k<m;k++){boolean closed=i.readBoolean();int nc=i.readInt();if(nc<1||nc>remaining)throw new IOException("Invalid construction segments");remaining-=nc;List<Cubic> cs=new ArrayList<>();for(int l=0;l<nc;l++)cs.add(new Cubic(point(i),point(i),point(i),point(i)));paths.add(new Shape(cs,closed,0xff000000,0,1));}fs.add(new Folder(name,paths,show));}return new Construction(fs,pivot,color,width,visible,last);}
}
