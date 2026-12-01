package com.vectordraw.core;
import java.io.*;
import java.util.zip.CRC32;
/** Explicit resolution limits; no implicit downscaling. PNG physical dimensions via pHYs. */
public final class ExportSizing {
    private ExportSizing(){}
    public static final class RasterPlan {
        public final int width,height,ppm;
        private RasterPlan(int width,int height,int ppm){this.width=width;this.height=height;this.ppm=ppm;}
        public double scale(){return ppm/1000.0;}
    }
    /** Quantize requested DPI once; round the pixel extent up so neither axis clips artwork. */
    public static RasterPlan rasterPlan(double w,double h,int dpi){
        if(!Double.isFinite(w)||!Double.isFinite(h)||w<=0||h<=0||dpi<72||dpi>1200)throw new IllegalArgumentException("Resolution must be 72–1200 DPI");
        int ppm=(int)Math.floor(dpi/.0254);double scale=ppm/1000.0;
        long x=Math.max(1,(long)Math.ceil(w*scale)),y=Math.max(1,(long)Math.ceil(h*scale));
        if(x>8192||y>8192||x*y>16_000_000)throw new IllegalArgumentException("Export exceeds 8192 pixels per side or 16 megapixels; choose lower DPI");return new RasterPlan((int)x,(int)y,ppm);
    }
    public static int[] pixels(double w,double h,int dpi){RasterPlan p=rasterPlan(w,h,dpi);return new int[]{p.width,p.height};}
    public static int points(double mm){if(!Double.isFinite(mm)||mm<1||mm>5000)throw new IllegalArgumentException("Invalid page size");return (int)Math.ceil(mm*72/25.4);}
    public static double pdfActualMm(double mm){return points(mm)*25.4/72;}
    /** Android encoder outputs PNG without physical resolution. Insert pHYs immediately after IHDR. */
    public static OutputStream pngResolution(OutputStream target,int width,int height,double mmW,double mmH){if(width<=0||height<=0||!Double.isFinite(mmW)||!Double.isFinite(mmH)||mmW<=0||mmH<=0)throw new IllegalArgumentException("Invalid PNG dimensions");double ppm=Math.floor(1000*Math.min(width/mmW,height/mmH));if(ppm<1||ppm>Integer.MAX_VALUE)throw new IllegalArgumentException("Invalid raster pitch");return pngResolution(target,(int)ppm);}
    public static OutputStream pngResolution(OutputStream target,int ppm){if(ppm<=0)throw new IllegalArgumentException("Invalid raster pitch");return new OutputStream(){final ByteArrayOutputStream header=new ByteArrayOutputStream(33);boolean inserted=false;private void insert()throws IOException{byte[] b=header.toByteArray();byte[] sig={(byte)137,80,78,71,13,10,26,10};for(int i=0;i<8;i++)if(b[i]!=sig[i])throw new IOException("Invalid PNG signature");if(b[12]!=73||b[13]!=72||b[14]!=68||b[15]!=82)throw new IOException("Missing PNG IHDR");target.write(b);ByteArrayOutputStream payload=new ByteArrayOutputStream(13);DataOutputStream p=new DataOutputStream(payload);p.writeBytes("pHYs");p.writeInt(ppm);p.writeInt(ppm);p.writeByte(1);byte[] data=payload.toByteArray();CRC32 crc=new CRC32();crc.update(data);DataOutputStream out=new DataOutputStream(target);out.writeInt(9);out.write(data);out.writeInt((int)crc.getValue());inserted=true;}@Override public void write(int b)throws IOException{if(inserted)target.write(b);else{header.write(b);if(header.size()==33)insert();}}@Override public void write(byte[] b,int off,int len)throws IOException{while(len>0&&!inserted){write(b[off++]);len--;}if(len>0)target.write(b,off,len);}@Override public void flush()throws IOException{if(!inserted)throw new IOException("Incomplete PNG header");target.flush();}};}
}
