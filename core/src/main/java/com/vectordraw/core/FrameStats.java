package com.vectordraw.core;

/** Bounded, allocation-free recording; summary is computed only on explicit diagnostics export. */
public final class FrameStats {
    private final long[] values=new long[120];private int size,next;
    public void record(long nanos){if(nanos<0)return;values[next]=nanos;next=(next+1)%values.length;size=Math.min(size+1,values.length);}
    public String summary(){if(size==0)return "drawSamples=0\n";long[] a=java.util.Arrays.copyOf(values,size);java.util.Arrays.sort(a);return "drawSamples="+size+"\ndrawP50Micros="+a[(size-1)/2]/1000+"\ndrawP95Micros="+a[(int)Math.ceil(size*.95)-1]/1000+"\n";}
}
