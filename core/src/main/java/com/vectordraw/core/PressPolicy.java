package com.vectordraw.core;

/** Movement arbitration for controls only. Native Android owns long-click timing. */
public final class PressPolicy {
    public enum Result { PENDING, SCRUB, CANCELLED }
    private final double slop;
    private final boolean scrub;
    private Result result=Result.PENDING;
    public PressPolicy(double slop,boolean scrub){if(!Double.isFinite(slop)||slop<0)throw new IllegalArgumentException("Invalid touch slop");this.slop=slop;this.scrub=scrub;}
    public Result move(double dx,double dy){
        if(!Double.isFinite(dx)||!Double.isFinite(dy))return cancel();
        if(result==Result.PENDING&&Math.hypot(dx,dy)>slop)result=scrub&&Math.abs(dy)>Math.abs(dx)?Result.SCRUB:Result.CANCELLED;
        return result;
    }
    public Result cancel(){return result=Result.CANCELLED;}
    public Result result(){return result;}
    /** Upward drag increases values; 120 dp doubles width or adds 50 opacity points. */
    public static double width(double initial,double upDp){return Math.max(.001,Math.min(100,initial*Math.pow(2,upDp/120)));}
    public static int opacity(int initial,double upDp){return (int)Math.round(Math.max(0,Math.min(255,initial+upDp*255/240)));}
}
