package com.vectordraw.app;
import android.graphics.*;
import android.graphics.pdf.PdfDocument;
import com.vectordraw.core.*;
import java.io.*;
/** Bounded exports exclude photo references, selection UI and construction guides. */
final class ArtworkExport {
    private ArtworkExport(){}
    static Bitmap raster(Document d,int dpi,boolean white){ExportSizing.RasterPlan plan=ExportSizing.rasterPlan(d.width(),d.height(),dpi);Bitmap b=Bitmap.createBitmap(plan.width,plan.height,Bitmap.Config.ARGB_8888);try{Canvas c=new Canvas(b);if(white)c.drawColor(Color.WHITE);double z=plan.scale();VectorRenderer.artwork(c,d,(plan.width-d.width()*z)/2,(plan.height-d.height()*z)/2,z);return b;}catch(RuntimeException|Error e){b.recycle();throw e;}}
    static void png(Document d,OutputStream out,int dpi,boolean white)throws IOException{Bitmap b=raster(d,dpi,white);try{OutputStream stream=ExportSizing.pngResolution(out,ExportSizing.rasterPlan(d.width(),d.height(),dpi).ppm);if(!b.compress(Bitmap.CompressFormat.PNG,100,stream))throw new IOException("PNG encoder failed");stream.flush();}finally{b.recycle();}}
    static void pdf(Document d,OutputStream out)throws IOException{if(d.hasBlending())throw new IllegalArgumentException("PDF vector export does not support blend modes; use PNG or SVG");PdfDocument pdf=new PdfDocument();try{PdfDocument.Page page=pdf.startPage(new PdfDocument.PageInfo.Builder(ExportSizing.points(d.width()),ExportSizing.points(d.height()),1).create());try{VectorRenderer.artwork(page.getCanvas(),d,0,0,72/25.4);}finally{pdf.finishPage(page);}pdf.writeTo(out);}finally{pdf.close();}}
}
