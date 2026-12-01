package com.vectordraw.core;
/** Conservative screening estimate for local-float display paths. Never used for authoritative geometry/export. */
public final class RenderPrecision {
    private RenderPrecision(){}
    public static boolean localSafe(double extent,double tx,double ty,double scale){
        if(!Double.isFinite(extent)||extent<0||!Double.isFinite(tx)||!Double.isFinite(ty)||!Double.isFinite(scale)||scale<=0)return false;
        float e=(float)extent,z=(float)scale,x=(float)Math.abs(tx),y=(float)Math.abs(ty);
        double screen=extent*scale+Math.max(Math.abs(tx),Math.abs(ty));
        if(!Float.isFinite(e)||!Float.isFinite(z)||!Float.isFinite(x)||!Float.isFinite(y)||!Double.isFinite(screen)||screen>1e7||z==0)return false;
        double estimate=4*(Math.ulp(e)*scale+Math.ulp(z)*extent+Math.max(Math.ulp(x),Math.ulp(y))+Math.ulp((float)screen));
        return estimate<=.05;
    }
}
