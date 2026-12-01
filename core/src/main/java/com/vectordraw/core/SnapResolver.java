package com.vectordraw.core;

import java.util.List;
import static com.vectordraw.core.Document.*;
import static com.vectordraw.core.Geometry.*;

/** Deterministic priority before distance. No document mutations or coordinate rounding. */
public final class SnapResolver {
    private SnapResolver() {}
    public enum Kind { ANCHOR, INTERSECTION, MIDPOINT, GUIDE, GRID, NONE }
    public static final class Hit {
        public final V point; public final Kind kind;
        Hit(V point, Kind kind) { this.point=point; this.kind=kind; }
    }
    private static final class Search {
        final V query; final double radius; V best; double distance; Kind kind=Kind.NONE;
        Search(V p,double r){query=p;radius=r;best=p;distance=r;}
        void offer(V p,Kind k){double d=query.distance(p);if(d<=radius&&(k.ordinal()<kind.ordinal()||k==kind&&d<distance)){best=p;kind=k;distance=d;}}
    }
    /** Manual documents only. Exclude the entire edited object to avoid self-snapping. */
    public static Hit resolve(Document d,V p,double radius,int excludeLayer,int excludeShape,List<V> intersections,boolean geometry,boolean guides,boolean grid,double step){
        if(!Double.isFinite(radius)||radius<0)throw new IllegalArgumentException("Invalid snap radius");
        Search s=new Search(p,radius);
        if(geometry&&!d.repeat){
            for(int i=0;i<d.layers.size();i++){Layer l=d.layers.get(i);if(!l.visible||l.opacity==0||l.clip!=null)continue;
                for(int j=0;j<l.shapes.size();j++){if(i==excludeLayer&&j==excludeShape)continue;Shape sh=l.shapes.get(j);
                    for(Contour t:sh.contours)for(Cubic c:t.curves){s.offer(c.a,Kind.ANCHOR);s.offer(c.d,Kind.ANCHOR);}
                }
            }
        }
        if(s.kind==Kind.ANCHOR)return new Hit(s.best,s.kind);
        for(V v:intersections)s.offer(v,Kind.INTERSECTION);
        if(s.kind==Kind.INTERSECTION)return new Hit(s.best,s.kind);
        if(geometry&&!d.repeat){
            for(int i=0;i<d.layers.size();i++){Layer l=d.layers.get(i);if(!l.visible||l.opacity==0||l.clip!=null)continue;for(int j=0;j<l.shapes.size();j++){if(i==excludeLayer&&j==excludeShape)continue;for(Contour t:l.shapes.get(j).contours)for(Cubic c:t.curves){if(p.x<Math.min(Math.min(c.a.x,c.b.x),Math.min(c.c.x,c.d.x))-radius||p.x>Math.max(Math.max(c.a.x,c.b.x),Math.max(c.c.x,c.d.x))+radius||p.y<Math.min(Math.min(c.a.y,c.b.y),Math.min(c.c.y,c.d.y))-radius||p.y>Math.max(Math.max(c.a.y,c.b.y),Math.max(c.c.y,c.d.y))+radius)continue;s.offer(c.at(.5),Kind.MIDPOINT);}}}
            if(s.kind==Kind.MIDPOINT)return new Hit(s.best,s.kind);
            if(guides&&d.construction.visible)for(Construction.Folder f:d.construction.folders)if(f.visible)for(Shape sh:f.paths)for(Cubic c:sh.curves){s.offer(c.a,Kind.GUIDE);s.offer(c.d,Kind.GUIDE);s.offer(c.at(.5),Kind.GUIDE);}
        }
        if(grid){V q=Geometry.snap(p,step,radius);if(q!=p)s.offer(q,Kind.GRID);}
        return new Hit(s.best,s.kind);
    }
    /** Constrain a straight segment in document space; no snapping after constraint. */
    public static V constrain(V origin,V p,int degrees,double length){
        if(degrees!=0&&degrees!=45&&degrees!=90||!Double.isFinite(length)||length<0||length>5000)throw new IllegalArgumentException("Invalid line constraint");
        double dx=p.x-origin.x,dy=p.y-origin.y,r=Math.hypot(dx,dy);if(r==0)return origin;
        double a=Math.atan2(dy,dx);if(degrees!=0){double step=Math.toRadians(degrees);a=Math.rint(a/step)*step;}if(length>0)r=length;
        return new V(origin.x+r*Math.cos(a),origin.y+r*Math.sin(a));
    }
}
