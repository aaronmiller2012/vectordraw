package com.vectordraw.core;
import java.util.*;
import static com.vectordraw.core.Document.*;
import static com.vectordraw.core.Geometry.*;

/** Boolean-only sanitation. Never remove a loop merely because its endpoints coincide. */
public final class TopologySafety {
    private TopologySafety(){}
    private static boolean same(V a,V b){return a.x==b.x&&a.y==b.y;}
    /**
     * Reject distinct double coordinates of one operand collapsing to one local float control point:
     * that operand has a feature smaller than float precision. A point of one operand that collapses
     * onto a point of the other is coincident geometry (typically a previous native result, read back
     * through float, meeting the next operand's exactly computed point); Skia receives one shared vertex.
     */
    public static void requireDistinctFloatPoints(Shape a,Shape b,V origin){
        for(Shape s:new Shape[]{a,b}){Map<Long,V> seen=new HashMap<>();for(Contour t:s.contours)for(Cubic c:t.curves)for(V p:new V[]{c.a,c.b,c.c,c.d}){
            double x=p.x-origin.x,y=p.y-origin.y;float fx=(float)x,fy=(float)y;
            if(!Float.isFinite(fx)||!Float.isFinite(fy)||Math.abs(x-fx)>.001||Math.abs(y-fy)>.001)throw new IllegalArgumentException("Input exceeds Pathfinder float precision");
            long k=((long)Float.floatToIntBits(fx==0?0:fx)<<32)|(Float.floatToIntBits(fy==0?0:fy)&0xffffffffL);V old=seen.putIfAbsent(k,p);
            if(old!=null&&old.distance(p)>Math.max(1e-12,8*Math.ulp(Math.max(1,Math.max(Math.abs(p.x),Math.abs(p.y))))))throw new IllegalArgumentException("Distinct control points collapse at Pathfinder float precision; isolate the geometry or increase its scale");
        }}
    }
    public static Shape sanitize(Shape s){
        RichStyle.plain(s);if(!s.closed)throw new IllegalArgumentException("Boolean operands must be closed");
        List<Contour> out=new ArrayList<>();boolean changed=false;
        for(Contour t:s.contours){List<Cubic> cs=new ArrayList<>();for(Cubic c:t.curves){if(same(c.a,c.b)&&same(c.a,c.c)&&same(c.a,c.d)){changed=true;continue;}cs.add(c);}
            if(cs.isEmpty())throw new IllegalArgumentException("Point-only contour cannot be a Boolean operand");out.add(new Contour(cs,true));}
        return changed?new Shape(out,s.fillRule,s.stroke,s.fill,s.width):s;
    }
}
