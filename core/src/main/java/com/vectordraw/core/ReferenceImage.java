package com.vectordraw.core;
import java.io.*;
/** Locked underlay. Immutable image payload is shared between metadata edits and undo snapshots. */
public final class ReferenceImage {
    public static final int MAX_SIDE=1280, MAX_BYTES=7*1024*1024;
    public static final class Asset {
        private final byte[] png;
        public final int width,height;
        public Asset(byte[] bytes) {
            if(bytes==null||bytes.length<33||bytes.length>MAX_BYTES)throw new IllegalArgumentException("Reference size limit");
            byte[] sig={(byte)137,80,78,71,13,10,26,10};for(int k=0;k<8;k++)if(bytes[k]!=sig[k])throw new IllegalArgumentException("Expected PNG");
            if(integer(bytes,8)!=13||integer(bytes,12)!=0x49484452)throw new IllegalArgumentException("Invalid PNG header");
            width=integer(bytes,16);height=integer(bytes,20);
            if(width<1||height<1||width>MAX_SIDE||height>MAX_SIDE)throw new IllegalArgumentException("Reference dimensions exceed limit");
            // Check the bounded PNG container (not the decompressed pixel stream).
            int at=8;boolean idat=false,end=false;while(at<bytes.length){if(bytes.length-at<12)throw new IllegalArgumentException("Truncated PNG chunk");int n=integer(bytes,at),type=integer(bytes,at+4);if(n<0||n>bytes.length-at-12)throw new IllegalArgumentException("Invalid PNG chunk size");java.util.zip.CRC32 crc=new java.util.zip.CRC32();crc.update(bytes,at+4,n+4);if((int)crc.getValue()!=integer(bytes,at+8+n))throw new IllegalArgumentException("Invalid PNG checksum");if(type==0x49484452&&at!=8)throw new IllegalArgumentException("Duplicate PNG header");if(type==0x49444154)idat=true;if(type==0x49454e44){if(n!=0||at+12!=bytes.length)throw new IllegalArgumentException("Invalid PNG end");end=true;}at+=12+n;}if(!idat||!end)throw new IllegalArgumentException("Incomplete PNG");
            png=bytes.clone();
        }
        private static int integer(byte[] b,int i){return ((b[i]&255)<<24)|((b[i+1]&255)<<16)|((b[i+2]&255)<<8)|(b[i+3]&255);}
        public byte[] bytes(){return png.clone();}
        public int size(){return png.length;}
    }
    public final Asset asset;public final double x,y,width,height;public final int opacity;public final boolean visible;
    public ReferenceImage(Asset asset,double x,double y,double width,double height,int opacity,boolean visible){
        if(asset==null||!Double.isFinite(x)||!Double.isFinite(y)||!Double.isFinite(width)||!Double.isFinite(height)||Math.abs(x)>100000||Math.abs(y)>100000||width<.001||height<.001||width>10000||height>10000||opacity<0||opacity>255)throw new IllegalArgumentException("Invalid reference placement");
        this.asset=asset;this.x=x;this.y=y;this.width=width;this.height=height;this.opacity=opacity;this.visible=visible;
    }
    public static ReferenceImage fit(Asset a,double w,double h){double scale=Math.min(w/a.width,h/a.height);return new ReferenceImage(a,(w-a.width*scale)/2,(h-a.height*scale)/2,a.width*scale,a.height*scale,128,true);}
    public ReferenceImage placement(double x,double y,double w,double h,int alpha,boolean show){return new ReferenceImage(asset,x,y,w,h,alpha,show);}
    void write(DataOutputStream o)throws IOException{o.writeDouble(x);o.writeDouble(y);o.writeDouble(width);o.writeDouble(height);o.writeByte(opacity);o.writeBoolean(visible);o.writeInt(asset.png.length);o.write(asset.png);}
    static ReferenceImage read(DataInputStream i)throws IOException{double x=i.readDouble(),y=i.readDouble(),w=i.readDouble(),h=i.readDouble();int a=i.readUnsignedByte();boolean show=i.readBoolean();int n=i.readInt();if(n<33||n>MAX_BYTES)throw new IOException("Invalid reference payload size");byte[] b=new byte[n];i.readFully(b);return new ReferenceImage(new Asset(b),x,y,w,h,a,show);}
}
