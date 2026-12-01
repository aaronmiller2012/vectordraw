package com.vectordraw.core;
/** Conservative memory policies, not benchmark-derived hardware classifications. */
public enum HardwareProfile {
    LOW(128,12500,10000,20,8L*1024*1024), STANDARD(256,25000,20000,30,16L*1024*1024), FULL(512,50000,40000,40,24L*1024*1024);
    public final int entries,pathSegments,boundsSegments,undoDepth;public final long historyImageBytes;
    HardwareProfile(int entries,int pathSegments,int boundsSegments,int undoDepth,long historyImageBytes){this.entries=entries;this.pathSegments=pathSegments;this.boundsSegments=boundsSegments;this.undoDepth=undoDepth;this.historyImageBytes=historyImageBytes;}
    public static HardwareProfile forHeap(long bytes){return bytes<128L*1024*1024?LOW:bytes<256L*1024*1024?STANDARD:FULL;}
}
