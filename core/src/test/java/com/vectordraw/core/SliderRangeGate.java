package com.vectordraw.core;

public final class SliderRangeGate {
    private static int checks;
    private static void check(boolean pass){checks++;if(!pass)throw new AssertionError("Slider range check "+checks);}
    public static void main(String[] args){
        SliderRange[] ranges={new SliderRange(.001,100,.001,SliderRange.Mapping.LOG),new SliderRange(-1e7,1e7,.001,SliderRange.Mapping.SIGNED_LOG),new SliderRange(1,10000,1,SliderRange.Mapping.LINEAR),new SliderRange(0,90,45,SliderRange.Mapping.LINEAR),new SliderRange(72,1200,1,SliderRange.Mapping.LINEAR),new SliderRange(0,1,.001,SliderRange.Mapping.LINEAR),new SliderRange(1,1,1,SliderRange.Mapping.LINEAR),new SliderRange(.1,100000,.01,SliderRange.Mapping.LOG),new SliderRange(-360,360,.01,SliderRange.Mapping.LINEAR),new SliderRange(1,5000,.001,SliderRange.Mapping.LOG)};
        for(SliderRange r:ranges){check(r.value(0)==r.min);check(r.value(r.ticks())==r.max);double last=r.min;for(int k=0;k<=r.ticks();k++){double v=r.value(k);check(v>=last&&v>=r.min&&v<=r.max);check(r.progress(v)>=0&&r.progress(v)<=r.ticks());check(r.nudge(v,-1)<=v+1e-7&&r.nudge(v,1)>=v-1e-7);last=v;}for(int k=0;k<=100;k++){double v=r.min+(r.max-r.min)*k/100.0;v=r.clamp(v);SliderRange fine=r.fine(v);for(int n=0;n<6;n++){check(fine.min>=r.min&&fine.max<=r.max&&fine.min<=v&&fine.max>=v);fine=fine.fine(v);}check(fine.max-fine.min<=Math.max(r.step*201,1e-7));}}
        SliderRange indices=ranges[2];for(int i=1;i<=10000;i++)check(indices.value(indices.progress(i))==i);
        SliderRange angles=ranges[3];check(angles.ticks()==2&&angles.value(0)==0&&angles.value(1)==45&&angles.value(2)==90);
        SliderRange signed=ranges[1];check(signed.value(signed.ticks()/2)==0);
        System.out.println("PASS slider ranges: "+checks+" checks (endpoints, monotonicity, discrete choices, precision zoom, bounds)");
    }
}
