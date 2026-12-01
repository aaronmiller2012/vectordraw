package com.vectordraw.core;
import java.io.*;import java.util.*;import java.awt.image.BufferedImage;import javax.imageio.ImageIO;
import static com.vectordraw.core.Document.*;import static com.vectordraw.core.Geometry.*;
public final class MediaGate {
    static int checks;
    static void check(boolean b){checks++;if(!b)throw new AssertionError("Media check "+checks);}
    static byte[] encode(Document d)throws IOException{ByteArrayOutputStream o=new ByteArrayOutputStream();Codec.write(d,o);return o.toByteArray();}
    static Document decode(byte[] data)throws IOException{return Codec.read(new ByteArrayInputStream(data));}
    static String svg(Document d)throws IOException{StringWriter w=new StringWriter();Svg.write(d,w,false);return w.toString();}
    static void invalid(Runnable r){boolean fail=false;try{r.run();}catch(IllegalArgumentException|IllegalStateException e){fail=true;}check(fail);}
    public static void main(String[] args)throws Exception{
        BufferedImage image=new BufferedImage(16,12,BufferedImage.TYPE_INT_ARGB);image.setRGB(3,2,0xffff3333);ByteArrayOutputStream p=new ByteArrayOutputStream();ImageIO.write(image,"png",p);byte[] png=p.toByteArray();ReferenceImage.Asset asset=new ReferenceImage.Asset(png);check(asset.width==16&&asset.height==12);check(Arrays.equals(asset.bytes(),png));byte[] clone=asset.bytes();clone[0]=0;check(asset.bytes()[0]==(byte)137);byte[] orig=png.clone();ReferenceImage.Asset defensive=new ReferenceImage.Asset(orig);orig[0]=0;check(defensive.bytes()[0]==(byte)137);
        Shape shape=Shape.poly(Arrays.asList(new V(2,2),new V(3,4)),false,0xff000000,0,1);Document base=Document.fresh(false).shape(0,-1,shape);Random rand=new Random(7007);
        for(int n=0;n<1000;n++){
            double w=1+rand.nextDouble()*4999,h=1+rand.nextDouble()*4999;
            Document d=base.paper(w,h);ReferenceImage r=ReferenceImage.fit(asset,w,h);d=d.reference(r);check(r.width<=w+1e-9&&r.height<=h+1e-9);check(Math.abs(r.x*2+r.width-w)<1e-8&&Math.abs(r.y*2+r.height-h)<1e-8);check(Math.abs(r.width/r.height-16.0/12)<1e-9);
            Document placed=d.reference(r.placement(-3,5,r.width,r.height,n%256,n%2==0));check(placed.reference.asset==asset);check(d.reference.opacity==128&&d.reference.visible);Document copy=decode(encode(placed));check(copy.width()==w&&copy.height()==h);check(copy.reference.x==-3&&copy.reference.y==5&&copy.reference.opacity==n%256&&copy.reference.visible==(n%2==0));check(Arrays.equals(copy.reference.asset.bytes(),png));check(Arrays.equals(encode(copy),encode(placed)));check(placed.shape(0,-1,shape).reference==placed.reference);check(LayerOps.duplicate(placed,0).reference==placed.reference);check(placed.paper(100,200).reference==placed.reference);check(placed.reference(null).layers.get(0).shapes.get(0)==shape);check(svg(placed).equals(svg(placed.reference(null))));check(svg(placed).contains("width=\""+Svg.n(w)+"mm\""));
        }
        for(double x:new double[]{0,.999,5001,Double.NaN,Double.POSITIVE_INFINITY})invalid(()->base.paper(x,100));invalid(()->Document.fresh(true).paper(20,20));invalid(()->Document.fresh(true).reference(ReferenceImage.fit(asset,120,120)));invalid(()->new ReferenceImage(asset,0,0,-1,1,128,true));invalid(()->new ReferenceImage(asset,0,0,1,1,256,true));invalid(()->new ReferenceImage.Asset(new byte[50]));byte[] bad=png.clone();bad[16]=127;invalid(()->new ReferenceImage.Asset(bad));
        byte[] corrupted=png.clone();corrupted[corrupted.length-1]^=1;invalid(()->new ReferenceImage.Asset(corrupted));invalid(()->new ReferenceImage.Asset(Arrays.copyOf(png,png.length-1)));
        byte[] packed=encode(base.reference(ReferenceImage.fit(asset,120,120)));for(int n=0;n<packed.length;n++){boolean rejected=false;try{decode(Arrays.copyOf(packed,n));}catch(IOException e){rejected=true;}check(rejected);}
        // Explicit legacy v3 fixture including blend ID and no artboard/reference extension.
        ByteArrayOutputStream legacy=new ByteArrayOutputStream();DataOutputStream out=new DataOutputStream(legacy);out.writeInt(0x56445257);out.writeInt(3);out.writeBoolean(false);out.writeDouble(40);out.writeDouble(40);out.writeInt(3);out.writeInt(3);for(int k=0;k<4;k++)out.writeDouble(0);out.writeInt(1);out.writeUTF("Old");out.writeBoolean(true);out.writeBoolean(false);out.writeByte(123);out.writeByte(Composition.MULTIPLY.id);out.writeInt(0);out.flush();Document migrated=decode(legacy.toByteArray());check(migrated.reference==null&&migrated.width()==120&&migrated.height()==120&&migrated.layers.get(0).blend==Composition.MULTIPLY&&migrated.layers.get(0).opacity==123);
        System.out.println("PASS: "+checks+" media/artboard checks; 1,000 randomized dimensions, fit, immutable assets, metadata, legacy v3, truncation, SVG excludes reference.");
    }
}
