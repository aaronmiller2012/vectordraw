package com.vectordraw.core;

import java.util.*;
import static com.vectordraw.core.Geometry.*;

/** Device-independent stroke conditioning. Distances are in document mm, not display pixels. */
public final class StrokeDynamics {
    private StrokeDynamics() {}
    public static final int MAX_SAMPLES=1800;
    public static final class Settings {
        public final double pressure, tilt, smoothingMm;
        public Settings(double pressure,double tilt,double smoothingMm){
            if(!valid(pressure,0,1)||!valid(tilt,0,1)||!valid(smoothingMm,0,5))
                throw new IllegalArgumentException("Pressure/tilt must be 0–1; smoothing 0–5 mm");
            this.pressure=pressure;this.tilt=tilt;this.smoothingMm=smoothingMm;
        }
    }
    private static boolean valid(double v,double lo,double hi){return Double.isFinite(v)&&v>=lo&&v<=hi;}
    public static double normalizePressure(double raw,double min,double max){
        if(!Double.isFinite(raw))return 1;
        if(!Double.isFinite(min)||!Double.isFinite(max)||max-min<1e-9){min=0;max=1;}
        return Math.max(0,Math.min(1,(raw-min)/(max-min)));
    }
    /** Symmetric local filter; sharp turns and endpoints are fixed, displacement explicitly bounded. */
    public static List<Brush.Sample> condition(List<Brush.Sample> input,Settings settings){
        if(input.size()>MAX_SAMPLES)throw new IllegalArgumentException("Stroke exceeds sample capacity");
        ArrayList<Brush.Sample> result=new ArrayList<>(input.size());
        for(int i=0;i<input.size();i++){
            Brush.Sample s=Objects.requireNonNull(input.get(i));V p=s.p;
            if(i>0&&i+1<input.size()&&settings.smoothingMm>0){
                V a=input.get(i-1).p,b=input.get(i+1).p;
                double l=a.distance(p),r=p.distance(b);
                if(l>1e-9&&r>1e-9){
                    double cosine=((p.x-a.x)*(b.x-p.x)+(p.y-a.y)*(b.y-p.y))/(l*r);
                    if(cosine>.5){V target=a.lerp(b,l/(l+r));double dist=p.distance(target);
                        if(dist>1e-12)p=p.lerp(target,Math.min(.5,settings.smoothingMm/dist));}
                }
            }
            result.add(new Brush.Sample(p,1-settings.pressure*(1-s.pressure),s.tilt,s.orientation,s.timeMs));
        }
        return result;
    }
    /** Bounded preview work. Always keep the first and last observed point. Never used for final geometry. */
    public static List<Brush.Sample> preview(List<Brush.Sample> input,int limit){
        if(limit<2)throw new IllegalArgumentException("Preview limit");
        if(input.size()<=limit)return input;
        ArrayList<Brush.Sample> result=new ArrayList<>(limit);
        // Preserve the newest quarter at full fidelity so preview motion does not jump at the tip.
        int tail=Math.max(1,limit/4),prefix=limit-tail,tailStart=input.size()-tail;
        if(prefix==1)result.add(input.get(0));else for(int i=0;i<prefix;i++)result.add(input.get((int)((long)i*(tailStart-1)/(prefix-1))));
        for(int i=tailStart;i<input.size();i++)result.add(input.get(i));
        return result;
    }
}
