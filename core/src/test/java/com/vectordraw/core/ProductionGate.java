package com.vectordraw.core;
import java.io.*;
import java.util.*;
import static com.vectordraw.core.Document.*;
import static com.vectordraw.core.Geometry.*;
public final class ProductionGate {
    private static int checks;
    private static void check(boolean ok){checks++;if(!ok)throw new AssertionError("Production check "+checks);}
    private static void reject(Runnable r){try{r.run();throw new AssertionError("Expected rejection");}catch(IllegalArgumentException expected){checks++;}}
    private static Shape rect(double x,double y,double w,double h){return Shape.poly(Arrays.asList(new V(x,y),new V(x+w,y),new V(x+w,y+h),new V(x,y+h)),true,0,0xff229966,.5);}
    private static byte[] encode(Document d)throws IOException{ByteArrayOutputStream out=new ByteArrayOutputStream();Codec.write(d,out);return out.toByteArray();}
    private static void fixtures()throws IOException{
        String[] files={"build001-v1.vdraw","build003-v2.vdraw","build006-v3.vdraw","build007-v4.vdraw","build010-v5.vdraw","build014-v6.vdraw","build015-v7.vdraw"};
        for(int i=0;i<files.length;i++){byte[] data;try(InputStream in=ProductionGate.class.getResourceAsStream("/"+files[i])){check(in!=null);ByteArrayOutputStream b=new ByteArrayOutputStream();byte[] buf=new byte[1024];int n;while((n=in.read(buf))!=-1)b.write(buf,0,n);data=b.toByteArray();}DataInputStream header=new DataInputStream(new ByteArrayInputStream(data));check(header.readInt()==0x56445257&&header.readInt()==i+1);Document d=Codec.read(new ByteArrayInputStream(data));byte[] latest=encode(d);check(Arrays.equals(latest,encode(Codec.read(new ByteArrayInputStream(latest)))));if(i<4||i==6){check(d.layers.get(0).name.equals("Fixture"));Shape s=d.layers.get(0).shapes.get(0);check(s.stroke==0xff123456&&s.width==.75&&!s.closed&&s.curves.size()==2);check(s.curves.get(0).a.distance(new V(10,10))==0&&s.curves.get(1).d.distance(new V(40,40))==0);}for(int j=0;j<Math.min(data.length,64);j++){try{Codec.read(new ByteArrayInputStream(Arrays.copyOf(data,j)));throw new AssertionError("Accepted truncated fixture");}catch(IOException expected){checks++;}}}
    }
    private static void plates()throws IOException{
        Shape a=rect(30,30,10,20),b=rect(50,50,15,20);
        Document base=Document.fresh(false).paper(254,127).shape(0,-1,a).layers(Arrays.asList(new Layer("private-name",true,false,Collections.singletonList(a)),new Layer("hidden",false,true,Collections.singletonList(b))));
        byte[] original=encode(base);Document p=ProductionTools.plate(base,1);check(p.width()==254&&p.height()==127);check(p.layers.size()==1&&p.layers.get(0).visible&&p.layers.get(0).locked&&p.layers.get(0).shapes.get(0)==b);check(Arrays.equals(original,encode(base)));
        Document first=ProductionTools.registered(ProductionTools.plate(base,0),3,4),second=ProductionTools.registered(p,3,4);check(first.layers.size()==2&&second.layers.size()==2);for(int i=0;i<4;i++){Shape m=first.layers.get(1).shapes.get(i),n=second.layers.get(1).shapes.get(i);check(m.closed&&m.stroke==0&&m.fill==0xff000000);check(Svg.path(m,new V(0,0)).equals(Svg.path(n,new V(0,0))));}
        Svg.validateCut(second);StringWriter sw=new StringWriter();Svg.writeCut(second,sw);check(sw.toString().contains("width=\"254mm\" height=\"127mm\""));check(Arrays.equals(original,encode(base)));
        reject(()->ProductionTools.registered(Document.fresh(false).shape(0,-1,rect(3,3,3,3)),3,4));reject(()->ProductionTools.registered(p,-1,4));reject(()->ProductionTools.registered(p,63,4));reject(()->ProductionTools.registered(Document.fresh(true),3,4));reject(()->ProductionTools.plate(Document.fresh(false),0));
        check(ProductionTools.registeredPlate(base,1,3,4).layers.size()==2);check(ProductionTools.swatches(base.layers.get(0)).equals("#229966"));Document blocked=base.layer(0,base.layers.get(0).shapes(Collections.singletonList(rect(3,3,2,2))));reject(()->ProductionTools.registeredPlate(blocked,1,3,4));
        String metrics=ProductionTools.metrics(base);check(metrics.contains("shapes=2\n")&&metrics.contains("hiddenLayers=1\n")&&!metrics.contains("private-name"));
        check(ProductionTools.toMm(10,ProductionTools.Unit.IN)==254);check(ProductionTools.toMm(12,ProductionTools.Unit.CM)==120);check(ProductionTools.fromMm(254,ProductionTools.Unit.IN)==10);reject(()->ProductionTools.toMm(Double.NaN,ProductionTools.Unit.MM));reject(()->ProductionTools.toMm(500,ProductionTools.Unit.IN));
        check(Arrays.equals(ProductionTools.cmyk(0xff000000),new double[]{0,0,0,1}));check(Arrays.equals(ProductionTools.cmyk(0xffffffff),new double[]{0,0,0,0}));check(Arrays.equals(ProductionTools.cmyk(0xffff0000),new double[]{0,1,1,0}));
        Thread.currentThread().interrupt();try{Svg.write(base,new StringWriter(),false);throw new AssertionError("Export ignored cancellation");}catch(InterruptedIOException expected){checks++;}finally{Thread.interrupted();}
    }
    private static void precision(){Random r=new Random(19007);for(int i=0;i<10000;i++){V[] p=new V[4];for(int j=0;j<4;j++)p[j]=new V(r.nextDouble()*2e7-1e7,r.nextDouble()*2e7-1e7);Cubic c=new Cubic(p[0],p[1],p[2],p[3]);double t=r.nextDouble();V old=c.a.lerp(c.b,t).lerp(c.b.lerp(c.c,t),t).lerp(c.b.lerp(c.c,t).lerp(c.c.lerp(c.d,t),t),t);V now=c.at(t);check(Double.doubleToLongBits(old.x)==Double.doubleToLongBits(now.x)&&Double.doubleToLongBits(old.y)==Double.doubleToLongBits(now.y));
        double extent=1+r.nextDouble()*5000,z=.001+r.nextDouble()*100,tx=r.nextDouble()*4000-2000,ty=r.nextDouble()*4000-2000;
        if(RenderPrecision.localSafe(extent,tx,ty,z)){double x=r.nextDouble()*extent,y=r.nextDouble()*extent;float actualX=(float)x*(float)z+(float)tx,actualY=(float)y*(float)z+(float)ty;check(Math.abs(actualX-(x*z+tx))<=.05&&Math.abs(actualY-(y*z+ty))<=.05);}}
        check(RenderPrecision.localSafe(120,100,100,2));check(!RenderPrecision.localSafe(1e7,1e7,1e7,100));check(!RenderPrecision.localSafe(1,0,0,Double.NaN));Document d=Document.fresh(false);Bounds b=new Bounds();check(d.offsets(b,0)==d.offsets(b,1));}
    public static void main(String[] args)throws Exception{fixtures();plates();precision();System.out.println("PASS production engineering: "+checks+" checks");}
}
