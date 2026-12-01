package com.vectordraw.core;

/** Shared bounded slider mapping. Log and signed-log mappings cover large ranges without losing small values. */
public final class SliderRange {
    public enum Mapping { LINEAR, LOG, SIGNED_LOG }
    public final double min,max,step; public final Mapping mapping;
    public SliderRange(double min,double max,double step,Mapping mapping){
        if(!Double.isFinite(min)||!Double.isFinite(max)||!Double.isFinite(step)||max<min||step<=0||mapping==null||mapping==Mapping.LOG&&min<=0)throw new IllegalArgumentException("Invalid slider range");
        this.min=min;this.max=max;this.step=step;this.mapping=mapping;
    }
    public double clamp(double v){if(!Double.isFinite(v))throw new IllegalArgumentException("Invalid slider value");return Math.max(min,Math.min(max,v));}
    private double encode(double v){switch(mapping){case LOG:return Math.log(v);case SIGNED_LOG:return Math.copySign(Math.log1p(Math.abs(v)/step),v);default:return v;}}
    private double decode(double v){switch(mapping){case LOG:return Math.exp(v);case SIGNED_LOG:return Math.copySign(Math.expm1(Math.abs(v))*step,v);default:return v;}}
    public int ticks(){if(mapping==Mapping.LINEAR)return (int)Math.max(1,Math.min(10000,Math.ceil((max-min)/step)));return 1000;}
    public int progress(double v){if(min==max)return 0;return (int)Math.round((encode(clamp(v))-encode(min))/(encode(max)-encode(min))*ticks());}
    public double value(int p){if(p<=0)return min;if(p>=ticks())return max;double x=decode(encode(min)+(encode(max)-encode(min))*p/ticks());return clamp(Math.rint(x/step)*step);}
    public SliderRange fine(double center){double c=clamp(center);int p=progress(c);double radius=Math.max(step*100,2*Math.max(Math.abs(c-value(Math.max(0,p-1))),Math.abs(value(Math.min(ticks(),p+1))-c)));return new SliderRange(Math.max(min,c-radius),Math.min(max,c+radius),step,Mapping.LINEAR);}
    public double nudge(double v,int direction){return clamp(Math.rint((v+direction*step)/step)*step);}
}
