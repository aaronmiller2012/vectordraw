package com.vectordraw.core;

import static com.vectordraw.core.Geometry.*;

/** Construction geometry uses world coordinates; measurement never changes a document. */
public final class PrecisionInstruments {
    private PrecisionInstruments() {}
    public static double angle(V a,V vertex,V b){
        double ax=a.x-vertex.x,ay=a.y-vertex.y,bx=b.x-vertex.x,by=b.y-vertex.y;
        if(Math.hypot(ax,ay)<1e-9||Math.hypot(bx,by)<1e-9)throw new IllegalArgumentException("Pick three distinct points");
        return Math.toDegrees(Math.atan2(Math.abs(ax*by-ay*bx),ax*bx+ay*by));
    }
    /** Infinite guide clipped to a finite rectangle using slab intersections. */
    public static V[] guide(V origin,double degrees,double x,double y,double width,double height){
        if(!Double.isFinite(degrees)||!Double.isFinite(width)||!Double.isFinite(height)||width<=0||height<=0)throw new IllegalArgumentException("Invalid guide");
        double a=Math.toRadians(degrees%360),dx=Math.cos(a),dy=Math.sin(a),lo=Double.NEGATIVE_INFINITY,hi=Double.POSITIVE_INFINITY;
        double[] p={origin.x,origin.y},d={dx,dy},min={x,y},max={x+width,y+height};
        for(int i=0;i<2;i++){
            if(Math.abs(d[i])<1e-12){if(p[i]<min[i]||p[i]>max[i])return new V[0];continue;}
            double t0=(min[i]-p[i])/d[i],t1=(max[i]-p[i])/d[i];lo=Math.max(lo,Math.min(t0,t1));hi=Math.min(hi,Math.max(t0,t1));
        }
        if(hi-lo<1e-9)return new V[0];
        return new V[]{new V(origin.x+dx*lo,origin.y+dy*lo),new V(origin.x+dx*hi,origin.y+dy*hi)};
    }
    /** 1, 2, 5 decade spacing; scales with zoom without unbounded tick generation. */
    public static double rulerStep(double pixelsPerMm,double targetPixels){
        if(!Double.isFinite(pixelsPerMm)||pixelsPerMm<=0||!Double.isFinite(targetPixels)||targetPixels<=0)throw new IllegalArgumentException("Invalid ruler scale");
        double raw=targetPixels/pixelsPerMm;if(raw<1e-6||raw>1e7)throw new IllegalArgumentException("Ruler scale out of range");
        double decade=Math.pow(10,Math.floor(Math.log10(raw))),factor=raw/decade;
        return decade*(factor<=1?1:factor<=2?2:factor<=5?5:10);
    }
}
