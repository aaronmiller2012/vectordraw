package com.vectordraw.app;

import android.content.ContentResolver;
import android.graphics.*;
import android.net.Uri;
import android.util.AtomicFile;
import com.vectordraw.core.*;
import static com.vectordraw.core.Document.*;
import static com.vectordraw.core.Geometry.*;
import java.io.*;

/** Bounded image preparation and artwork-only project thumbnails. Called off UI thread. */
final class ProjectMedia {
    private ProjectMedia(){}
    static ReferenceImage.Asset importImage(ContentResolver resolver,Uri uri)throws IOException {
        Bitmap bitmap=ImageDecoder.decodeBitmap(ImageDecoder.createSource(resolver,uri),(decoder,info,source)->{
            int w=info.getSize().getWidth(),h=info.getSize().getHeight();
            if(w<=0||h<=0||(long)w*h>100_000_000L)throw new IllegalArgumentException("Image exceeds 100 megapixels");
            double f=Math.min(1,ReferenceImage.MAX_SIDE/(double)Math.max(w,h));
            decoder.setTargetSize(Math.max(1,(int)Math.round(w*f)),Math.max(1,(int)Math.round(h*f)));
            decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
            decoder.setTargetColorSpace(ColorSpace.get(ColorSpace.Named.SRGB));
        });
        try{ByteArrayOutputStream out=new ByteArrayOutputStream();if(!bitmap.compress(Bitmap.CompressFormat.PNG,100,out))throw new IOException("Image conversion failed");return new ReferenceImage.Asset(out.toByteArray());}finally{bitmap.recycle();}
    }
    static Bitmap decode(ReferenceImage.Asset asset)throws IOException {
        byte[] data=asset.bytes();BitmapFactory.Options options=new BitmapFactory.Options();options.inJustDecodeBounds=true;BitmapFactory.decodeByteArray(data,0,data.length,options);
        if(options.outWidth!=asset.width||options.outHeight!=asset.height)throw new IOException("Invalid reference image");
        options.inJustDecodeBounds=false;options.inPreferredConfig=Bitmap.Config.ARGB_8888;Bitmap b=BitmapFactory.decodeByteArray(data,0,data.length,options);
        if(b==null)throw new IOException("Reference image cannot be decoded");return b;
    }
    static Bitmap thumbnail(Document d){
        Bitmap b=Bitmap.createBitmap(240,240,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(b);c.drawColor(0xffe7e7e7);
        float scale=(float)Math.min(232/d.width(),232/d.height());float w=(float)(d.width()*scale),h=(float)(d.height()*scale),x=(240-w)/2,y=(240-h)/2;
        Paint p=new Paint();p.setColor(Color.WHITE);c.drawRect(x,y,x+w,y+h,p);VectorRenderer.artwork(c,d,x,y,scale);return b;
    }
    static void writeAutosave(File file,Document d)throws IOException{
        AtomicFile current=new AtomicFile(file);
        if(file.exists()||new File(file+".bak").exists()){
            try(InputStream previous=current.openRead()){
                try{RecoveryCheckpoint.preserve(previous,new File(file.getParentFile(),RecoveryCheckpoint.NAME));}
                catch(IOException invalid){android.util.Log.w("VectorDraw","Checkpoint not updated; retaining existing checkpoint",invalid);}
            }catch(IOException ex){android.util.Log.w("VectorDraw","Previous autosave could not be read for checkpoint",ex);}
        }
        writeProject(file,d);
    }
    static void writeProject(File file,Document d)throws IOException{
        AtomicFile a=new AtomicFile(file);java.security.MessageDigest expected=sha256();FileOutputStream out=a.startWrite();boolean finished=false;
        try{Codec.write(d,new java.security.DigestOutputStream(out,expected));out.getFD().sync();a.finishWrite(out);finished=true;}finally{if(!finished)a.failWrite(out);}
        // AtomicFile may log an underlying rename error without throwing. Verify committed content before reporting success.
        java.security.MessageDigest actual=sha256();try(InputStream in=a.openRead()){byte[] buf=new byte[16384];int n;while((n=in.read(buf))!=-1)actual.update(buf,0,n);}
        if(!java.security.MessageDigest.isEqual(expected.digest(),actual.digest()))throw new IOException("Project commit verification failed");
    }
    private static java.security.MessageDigest sha256(){try{return java.security.MessageDigest.getInstance("SHA-256");}catch(java.security.NoSuchAlgorithmException e){throw new AssertionError(e);}}
    static void writeThumbnail(File file,Document d)throws IOException{Bitmap b=thumbnail(d);try{AtomicFile a=new AtomicFile(file);FileOutputStream out=a.startWrite();try{if(!b.compress(Bitmap.CompressFormat.PNG,100,out))throw new IOException("Thumbnail conversion failed");a.finishWrite(out);}catch(IOException|RuntimeException|OutOfMemoryError e){a.failWrite(out);throw e;}}finally{b.recycle();}}
}
