package com.vectordraw.core;

import java.util.*;
import static com.vectordraw.core.Geometry.*;
import static com.vectordraw.core.Document.*;

/** Consistently oriented convex hulls of consecutive circular nibs. One nonzero fill applies alpha once.
 * Circular arcs are cubic approximations. Overlapping hulls are not normalized cut contours. */
final class SweptBrush {
    private SweptBrush(){}
    private static V at(V p,double r,double a){return new V(p.x+r*Math.cos(a),p.y+r*Math.sin(a));}
    private static void arc(List<Cubic> cs,V p,double r,double start,double sweep,V first,V last){
        int n=Math.max(1,(int)Math.ceil(sweep/(Math.PI/2)));V a=first;
        for(int i=0;i<n;i++){
            double t=start+sweep*i/n,u=start+sweep*(i+1)/n,k=4./3*Math.tan((u-t)/4)*r;V b=i==n-1?last:at(p,r,u);
            cs.add(new Cubic(a,new V(a.x-k*Math.sin(t),a.y+k*Math.cos(t)),new V(b.x+k*Math.sin(u),b.y-k*Math.cos(u)),b));a=b;
        }
    }
    static List<Cubic> hull(V a,V b,double ra,double rb){
        double d=a.distance(b);List<Cubic> cs=new ArrayList<>();
        if(d<=Math.abs(ra-rb)){V p=ra>=rb?a:b;double r=Math.max(ra,rb);V q=at(p,r,0);arc(cs,p,r,0,2*Math.PI,q,q);return cs;}
        double dir=Math.atan2(b.y-a.y,b.x-a.x),angle=Math.acos(Math.max(-1,Math.min(1,(ra-rb)/d))),lo=dir-angle,hi=dir+angle;
        V al=at(a,ra,lo),bl=at(b,rb,lo),bh=at(b,rb,hi),ah=at(a,ra,hi);
        cs.add(Cubic.line(al,bl));arc(cs,b,rb,lo,2*angle,bl,bh);cs.add(Cubic.line(bh,ah));arc(cs,a,ra,hi,2*Math.PI-2*angle,ah,al);return cs;
    }
    static Shape build(List<Brush.Sample> samples,double[] radii,int color,double width){
        List<Contour> out=new ArrayList<>();List<Cubic> group=null;V origin=null;
        // Pack only very long strokes using retraced zero-area connectors, preserving winding.
        int perGroup=(samples.size()-2)/128+1;
        for(int i=1;i<samples.size();i++){
            List<Cubic> part=hull(samples.get(i-1).p,samples.get(i).p,radii[i-1],radii[i]);V start=part.get(0).a;
            if((i-1)%perGroup==0){if(group!=null)out.add(new Contour(group,true));group=new ArrayList<>();origin=start;group.addAll(part);}
            else{if(origin.distance(start)>0)group.add(Cubic.line(origin,start));group.addAll(part);if(origin.distance(start)>0)group.add(Cubic.line(start,origin));}
        }
        if(group!=null)out.add(new Contour(group,true));return new Shape(out,FillRule.NON_ZERO,0,color,width);
    }
}
