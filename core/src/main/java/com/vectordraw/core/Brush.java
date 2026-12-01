package com.vectordraw.core;
import java.util.*;
import static com.vectordraw.core.Geometry.*;
import static com.vectordraw.core.Document.*;

/** Vector nibs. Variable width strokes are editable filled paths, not overlapping translucent stamps. */
public final class Brush {
    private Brush() {}
    public enum Tip { TECHNICAL, ROUND, INK, CHISEL, TAPER }
    public static final class Sample {
        public final V p; public final double pressure,tilt,orientation; public final long timeMs;
        public Sample(V p,double pressure){this(p,pressure,0,0,0);}
        public Sample(V p,double pressure,double tilt,double orientation,long timeMs){this.p=Objects.requireNonNull(p);this.pressure=StrokeDynamics.normalizePressure(pressure,0,1);this.tilt=Double.isFinite(tilt)?Math.max(0,Math.min(Math.PI/2,tilt)):0;this.orientation=Double.isFinite(orientation)?Math.IEEEremainder(orientation,2*Math.PI):0;this.timeMs=timeMs;}
    }
    private static double radius(Tip tip,double width,double pressure,V tangent,double fraction){
        double f;
        switch(tip){
            case ROUND:f=.35+.65*pressure;break;
            case INK:f=.12+.88*Math.sqrt(pressure);break;
            case CHISEL:double a=Math.atan2(tangent.y,tangent.x)-Math.PI/4;f=(.35+.65*pressure)*Math.sqrt(Math.sin(a)*Math.sin(a)+.09*Math.cos(a)*Math.cos(a));break;
            case TAPER:f=(.2+.8*pressure)*Math.max(.08,Math.min(1,Math.min(fraction,1-fraction)*5));break;
            default:f=1;
        }
        return Math.max(.00005,width*f/2);
    }
    private static V unit(V a,V b){double d=a.distance(b);return d<1e-12?new V(1,0):new V((b.x-a.x)/d,(b.y-a.y)/d);}
    public static Shape stroke(Tip tip,List<Sample> input,double width,int color,double tolerance){return build(tip,input,width,color,tolerance,0);}
    public static Shape stroke(Tip tip,List<Sample> input,double width,int color,double tolerance,StrokeDynamics.Settings settings){return build(tip,StrokeDynamics.condition(input,settings),width,color,tolerance,settings.tilt);}
    private static double dynamicRadius(Tip tip,double width,Sample sample,V tangent,double fraction,double tiltStrength){
        double r=radius(tip,width,sample.pressure,tangent,fraction);
        if(tip==Tip.TECHNICAL)return r;
        double t=tiltStrength*Math.sin(sample.tilt);
        if(tip==Tip.CHISEL){double a=Math.atan2(tangent.y,tangent.x)-sample.orientation;double nib=Math.sqrt(Math.sin(a)*Math.sin(a)+.09*Math.cos(a)*Math.cos(a));double oriented=width*(.35+.65*sample.pressure)*nib/2;return Math.max(.00005,r*(1-t)+oriented*t);}
        return Math.min(width,r*(1+.65*t));
    }
    private static Shape build(Tip tip,List<Sample> input,double width,int color,double tolerance,double tiltStrength){
        if(input.isEmpty())return null;if(!Double.isFinite(width)||width<.001||width>100||!Double.isFinite(tolerance)||tolerance<=0)throw new IllegalArgumentException("Invalid brush settings");
        List<Sample> s=new ArrayList<>();for(Sample p:input){if(s.isEmpty()||s.get(s.size()-1).p.distance(p.p)>1e-9)s.add(p);else s.set(s.size()-1,p);}
        if(s.size()==1){Sample p=s.get(0);double d=dynamicRadius(tip,width,p,new V(1,0),.5,tiltStrength)*2;return new Outline(Outline.Kind.CIRCLE,p.p,Math.max(.001,d),Math.max(.001,d),0,3).filled(color,width);}
        if(tip==Tip.TECHNICAL){List<V> p=new ArrayList<>();for(Sample q:s)p.add(q.p);return Shape.poly(Geometry.simplify(p,tolerance),false,color,0,width);}
        // Keep pressure samples, bound geometry, and use one outline so alpha is applied once.
        if(s.size()>1800)throw new IllegalArgumentException("Stroke too long; lift the pen and continue");
        int n=s.size();double[] length=new double[n];for(int i=1;i<n;i++)length[i]=length[i-1]+s.get(i-1).p.distance(s.get(i).p);
        List<V> left=new ArrayList<>(),right=new ArrayList<>();V first=null,last=null;double r0=0,r1=0;double[] radii=new double[n];boolean reversal=false;
        for(int i=0;i<n;i++){V tangent=unit(s.get(Math.max(0,i-1)).p,s.get(Math.min(n-1,i+1)).p);double r=dynamicRadius(tip,width,s.get(i),tangent,length[i]/length[n-1],tiltStrength);radii[i]=r;if(i>0&&i<n-1){V in=unit(s.get(i-1).p,s.get(i).p),out=unit(s.get(i).p,s.get(i+1).p);if(in.x*out.x+in.y*out.y<.5)reversal=true;}V normal=new V(-tangent.y*r,tangent.x*r);left.add(s.get(i).p.add(normal));right.add(s.get(i).p.sub(normal));if(i==0){first=tangent;r0=r;}if(i==n-1){last=tangent;r1=r;}}
        List<V> poly=new ArrayList<>(left);cap(poly,s.get(n-1).p,last,r1,true);for(int i=n-1;i>=0;i--)poly.add(right.get(i));cap(poly,s.get(0).p,first,r0,false);poly.add(poly.get(0));if(reversal||!PolygonSafety.simple(Collections.singletonList(poly)))return SweptBrush.build(s,radii,color,width);return Shape.poly(poly,true,0,color,width);
    }
    private static void cap(List<V> p,V center,V tangent,double r,boolean end){double a=Math.atan2(tangent.y,tangent.x)+(end?Math.PI/2:-Math.PI/2);for(int i=1;i<8;i++){double t=a-Math.PI*i/8;p.add(center.add(new V(r*Math.cos(t),r*Math.sin(t))));}}
}
