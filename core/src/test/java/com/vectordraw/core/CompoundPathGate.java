package com.vectordraw.core;

import java.io.*;
import java.util.*;
import static com.vectordraw.core.Document.*;
import static com.vectordraw.core.Geometry.*;

/** Tests the authoritative double model, not Android native PathOps. */
public final class CompoundPathGate {
    private static int checks;
    private static void ok(boolean b){checks++;if(!b)throw new AssertionError("Compound check "+checks);}
    private static void reject(Runnable r){try{r.run();}catch(IllegalArgumentException|IllegalStateException expected){checks++;return;}throw new AssertionError("Expected rejection");}
    private static Contour rectangle(double x,double y,double w,double h,boolean reverse){
        List<V> p=new ArrayList<>(Arrays.asList(new V(x,y),new V(x+w,y),new V(x+w,y+h),new V(x,y+h)));
        if(reverse)Collections.reverse(p);
        return Shape.poly(p,true,0xff123456,0,.5).contours.get(0);
    }
    private static Document document(Shape s){return Document.fresh(false).shape(0,-1,s);}
    private static boolean at(Shape s,double x,double y){return ManualEdit.contains(s,new V(x,y));}
    private static Shape shape(FillRule r,Contour... t){return new Shape(Arrays.asList(t),r,0xff123456,0xff654321,.5);}
    private static byte[] bytes(Document d)throws IOException{ByteArrayOutputStream out=new ByteArrayOutputStream();Codec.write(d,out);return out.toByteArray();}
    private static Document read(byte[] b)throws IOException{return Codec.read(new ByteArrayInputStream(b));}
    private static Shape first(Document d){return d.layers.get(0).shapes.get(0);}
    public static void main(String[] args)throws Exception{
        Contour outer=rectangle(0,0,100,100,false),inner=rectangle(20,20,60,60,true),island=rectangle(40,40,20,20,false),other=rectangle(120,0,10,10,false);
        Shape s=shape(FillRule.NON_ZERO,outer,inner,island,other);
        ok(s.segmentCount==12&&s.contours.size()==4&&s.edges().size()==16);
        ok(at(s,5,5)&&!at(s,30,30)&&at(s,50,50)&&at(s,125,5)&&!at(s,110,5));
        Shape parity=shape(FillRule.EVEN_ODD,outer,rectangle(20,20,60,60,false),island,other);
        ok(at(parity,5,5)&&!at(parity,30,30)&&at(parity,50,50));
        ok(at(shape(FillRule.NON_ZERO,outer,rectangle(20,20,60,60,false)),30,30));
        Document d=document(s);byte[] encoded=bytes(d);Document decoded=read(encoded);ok(first(decoded).contours.size()==4);ok(Arrays.equals(encoded,bytes(decoded)));ok(!at(first(decoded),30,30));
        for(int i=0;i<encoded.length;i++){try{read(Arrays.copyOf(encoded,i));throw new AssertionError("Accepted truncation at "+i);}catch(IOException expected){checks++;}}
        StringWriter svg=new StringWriter();Svg.write(d,svg,false);String xml=svg.toString();ok(xml.contains("fill-rule=\"nonzero\""));ok(xml.split("M ",-1).length==5);ok(xml.split(" Z",-1).length==5);ok(xml.split("<path ",-1).length==2);
        StringWriter svg2=new StringWriter();Svg.write(document(parity),svg2,false);ok(svg2.toString().contains("fill-rule=\"evenodd\""));
        ok(ManualEdit.fill(d,0,new V(30,30),0xff0000ff,0)==d);Document colored=ManualEdit.fill(d,0,new V(50,50),0xff0000ff,0);ok(first(colored).fill==0xff0000ff&&first(colored).contours.size()==4);ok(first(colored).fillRule==s.fillRule);
        ok(ManualEdit.erase(d,0,Collections.singletonList(new V(30,30)),.5,.001,true)==d);ok(ManualEdit.erase(d,0,Collections.singletonList(new V(50,50)),.5,.001,true).layers.get(0).shapes.isEmpty());
        ok(ManualEdit.erase(d,0,Collections.singletonList(new V(50,50)),.5,.001,false)==d);
        ok(PointPicking.anchors(new V(120,0),Collections.singletonList(s),.01).distance(new V(120,0))==0);
        ok(s.bounds().maxX==130);ok(s.shift(new V(20,20)).bounds().maxX==150);
        Construction captured=d.construction.add("Compound reference",Collections.singletonList(s));ok(captured.folders.get(0).paths.size()==4);ok(read(bytes(d.construction(captured))).construction.folders.get(0).paths.size()==4);
        reject(()->Outline.custom(s));reject(()->PathEditing.cut(s,.5));reject(()->s.edit(0,0,new V(2,2)));reject(()->new Shape(Arrays.asList(outer,new Contour(inner.curves,false)),FillRule.EVEN_ODD,0,0xff123456,.5));
        reject(()->new Shape(Collections.nCopies(129,outer),FillRule.EVEN_ODD,0,0xff123456,.5));
        Shape edited=s.editContour(1,0,0,new V(21,80));ok(edited.contours.size()==4&&edited.contours.get(0)==outer&&edited.contours.get(2)==island);
        try(InputStream legacy=CompoundPathGate.class.getResourceAsStream("/build010-v5.vdraw")){ok(legacy!=null);Document old=Codec.read(legacy);ok(old.paperWidth==200&&old.paperHeight==300);ok(first(old).contours.size()==1&&first(old).fillRule==FillRule.NON_ZERO);ok(first(old).fill==0xff445566&&first(old).width==.75);ok(old.construction.folders.size()==1&&old.construction.pivot.distance(new V(4,5))==0);ok(at(first(old),5,5));}
        Random rng=new Random(1101);for(int i=0;i<1000;i++){
            double x=rng.nextDouble()*200-100,y=rng.nextDouble()*200-100,w=5+rng.nextDouble()*50,h=5+rng.nextDouble()*50;
            FillRule rule=i%2==0?FillRule.NON_ZERO:FillRule.EVEN_ODD;
            Shape ring=shape(rule,rectangle(x,y,w,h,false),rectangle(x+w*.25,y+h*.25,w*.5,h*.5,rule==FillRule.NON_ZERO));
            V filled=new V(x+w*.1,y+h*.1),hole=new V(x+w*.5,y+h*.5);ok(ManualEdit.contains(ring,filled)&&!ManualEdit.contains(ring,hole));
            Construction.Transform t=new Construction.Transform(new V(0,0),new V(30,20),rng.nextDouble()*360,.5+rng.nextDouble()*2,true,false);
            Shape moved=first(t.apply(document(ring),0,false));ok(moved.contours.size()==2&&moved.fillRule==rule);ok(ManualEdit.contains(moved,t.map(filled)));ok(!ManualEdit.contains(moved,t.map(hole)));
            Shape back=first(read(bytes(document(moved))));ok(back.contours.size()==2&&back.fillRule==rule);ok(!ManualEdit.contains(back,t.map(hole)));
        }
        System.out.println("PASS CompoundPathGate: "+checks+" checks (holes, islands, fill rules, mirror, migration, limits, codec and SVG)");
    }
}
