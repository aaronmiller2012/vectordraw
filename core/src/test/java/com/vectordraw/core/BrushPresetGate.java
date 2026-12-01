package com.vectordraw.core;
import java.util.*;
import static com.vectordraw.core.Geometry.*;

/** Independent nib presets and the exact numeric/logarithmic slider contract. */
public final class BrushPresetGate {
    private static int checks;
    private static void check(boolean result){checks++;if(!result)throw new AssertionError("Brush preset check "+checks);}
    private static void reject(Runnable r){try{r.run();throw new AssertionError("Accepted invalid preset");}catch(IllegalArgumentException expected){checks++;}}
    public static void main(String[] args){
        check(BrushPreset.defaults().same(new BrushPreset(.65,1,0,.02)));
        check(!BrushPreset.defaults().same(null));
        check(!BrushPreset.defaults().same(new BrushPreset(.65,.9,0,.02)));
        check(!BrushPreset.defaults().same(new BrushPreset(.66,1,0,.02)));
        check(!BrushPreset.defaults().same(new BrushPreset(.65,1,.1,.02)));
        check(!BrushPreset.defaults().same(new BrushPreset(.65,1,0,.03)));
        for(double invalid:new double[]{Double.NaN,Double.NEGATIVE_INFINITY,Double.POSITIVE_INFINITY,0,.0009,100.001})reject(()->new BrushPreset(invalid,1,0,.02));
        reject(()->new BrushPreset(1,1.01,0,0));reject(()->new BrushPreset(1,0,-.01,0));reject(()->new BrushPreset(1,0,0,5.01));
        double previous=0;
        for(int i=0;i<=1000;i++){double w=BrushPreset.widthAt(i);check(w>=.001&&w<=100);check(w>previous);check(BrushPreset.progressAt(w)==i);previous=w;}
        check(BrushPreset.widthAt(-1)==BrushPreset.widthAt(0));check(BrushPreset.widthAt(1001)==BrushPreset.widthAt(1000));
        List<Brush.Sample> input=Arrays.asList(new Brush.Sample(new V(0,0),.1),new Brush.Sample(new V(10,0),.5),new Brush.Sample(new V(20,0),1));
        EnumMap<Brush.Tip,BrushPreset> presets=new EnumMap<>(Brush.Tip.class);
        for(Brush.Tip tip:Brush.Tip.values())presets.put(tip,new BrushPreset(.5+tip.ordinal(),tip.ordinal()/4.0,0,.02));
        for(Brush.Tip tip:Brush.Tip.values()){
            BrushPreset p=presets.get(tip);check(p.width==.5+tip.ordinal());check(p.dynamics.pressure==tip.ordinal()/4.0);
            Document.Shape shape=Brush.stroke(tip,input,p.width,0xff000000,.001,p.dynamics);check(shape!=null);
        }
        BrushPreset off=new BrushPreset(2,0,0,0),on=new BrushPreset(2,1,0,0);
        for(Brush.Sample s:StrokeDynamics.condition(input,off.dynamics))check(s.pressure==1);
        List<Brush.Sample> modulated=StrokeDynamics.condition(input,on.dynamics);
        for(int i=0;i<input.size();i++)check(Math.abs(modulated.get(i).pressure-input.get(i).pressure)<1e-12);
        Document.Shape a=Brush.stroke(Brush.Tip.TECHNICAL,input,2,0xff000000,.001,off.dynamics),b=Brush.stroke(Brush.Tip.TECHNICAL,input,2,0xff000000,.001,on.dynamics);check(a.width==b.width&&a.segmentCount==b.segmentCount);
        System.out.println("PASS BrushPresetGate: "+checks+" checks");
    }
}
