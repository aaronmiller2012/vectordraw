package com.vectordraw.core;
import java.util.*;import java.io.*;
import static com.vectordraw.core.Geometry.*;import static com.vectordraw.core.Document.*;
public final class PathEditingGate {
    private static int checks;
    private static void ok(boolean b){checks++;if(!b)throw new AssertionError("check "+checks);}
    private static void fail(Runnable r){try{r.run();}catch(IllegalArgumentException|IllegalStateException ex){checks++;return;}throw new AssertionError("expected rejection");}
    private static Shape line(V a,V b){return new Shape(Collections.singletonList(Cubic.line(a,b)),false,0xff112233,0,.5);}
    private static Shape rect(double x,double y,double w,double h){return Shape.poly(Arrays.asList(new V(x,y),new V(x+w,y),new V(x+w,y+h),new V(x,y+h)),true,0xff112233,0,.5);}
    private static Document doc(Shape... s){Document d=Document.fresh(false);return d.layer(0,d.layers.get(0).shapes(Arrays.asList(s)));}
    private static V rnd(Random r){return new V(r.nextDouble()*200-100,r.nextDouble()*200-100);}
    public static void main(String[] args)throws Exception{
        Random r=new Random(1010);for(int i=0;i<2000;i++){
            Cubic c=new Cubic(rnd(r),rnd(r),rnd(r),rnd(r));double t=.0001+r.nextDouble()*.9998;Shape s=new Shape(Collections.singletonList(c),false,0xff112233,0,.5);List<Shape> parts=PathEditing.cut(s,t);ok(parts.size()==2);Cubic a=parts.get(0).curves.get(0),b=parts.get(1).curves.get(0);ok(a.d==b.a);ok(a.a==c.a&&b.d==c.d);for(int j=0;j<=10;j++){double u=j/10.;ok(a.at(u).distance(c.at(t*u))<1e-10);ok(b.at(u).distance(c.at(t+(1-t)*u))<1e-10);}
        }
        Shape a=rect(0,0,10,10),b=rect(20,0,10,10),c=rect(2,2,2,2);Document d=doc(a,b,c);List<Shape> open=PathEditing.cut(a,3.5);ok(open.size()==1&&!open.get(0).closed);ok(open.get(0).curves.size()==5);ok(open.get(0).curves.get(0).a.distance(new V(0,5))<1e-10);ok(open.get(0).curves.get(4).d.distance(new V(0,5))<1e-10);ok(PathEditing.cut(a,4).get(0).curves.size()==4);ok(PathEditing.cut(a,3.9999999999).get(0).curves.size()==4);
        fail(()->PathEditing.cut(line(new V(0,0),new V(1,1)),0));fail(()->PathEditing.cut(new Shape(a.curves,true,a.stroke,0xff112233,a.width),.5));
        ok(PathEditing.separateContours(Arrays.asList(a,b)).size()==2);fail(()->PathEditing.separateContours(Arrays.asList(a,c)));fail(()->PathEditing.separateContours(Arrays.asList(a,rect(10,0,5,5))));
        Document replaced=PathEditing.replacePair(d,0,0,1,Collections.singletonList(b));ok(replaced.layers.get(0).shapes.equals(Arrays.asList(b,c)));ok(d.layers.get(0).shapes.size()==3);fail(()->PathEditing.replacePair(d,0,0,2,Collections.singletonList(b)));fail(()->PathEditing.replacePair(d.layer(0,d.layers.get(0).metadata("Locked",true,true)),0,0,1,Collections.emptyList()));
        for(int i=0;i<1000;i++){double x=r.nextDouble()*100,y=r.nextDouble()*100,w=1+r.nextDouble()*50,h=1+r.nextDouble()*50;V[] v={new V(x,y),new V(x+w,y),new V(x+w,y+h),new V(x,y+h)};Shape[] src=new Shape[4];for(int j=0;j<4;j++)src[j]=r.nextBoolean()?line(v[j],v[(j+1)%4]):line(v[(j+1)%4],v[j]);Document original=doc(src),filled=PathEditing.fillBoundary(original,0,Arrays.asList(0,1,2,3),0,0xff123456);List<Shape> ss=filled.layers.get(0).shapes;ok(ss.size()==5);Shape f=ss.get(0);ok(f.closed&&f.stroke==0&&f.fill==0xff123456);ok(f.curves.size()==4);ok(ManualEdit.contains(f,new V(x+w/2,y+h/2)));for(int j=0;j<4;j++)ok(ss.get(j+1)==src[j]);ok(original.layers.get(0).shapes.size()==4);if(i==0){ByteArrayOutputStream out=new ByteArrayOutputStream();Codec.write(filled,out);Document back=Codec.read(new ByteArrayInputStream(out.toByteArray()));ok(back.layers.get(0).shapes.get(0).fill==f.fill);StringWriter svg=new StringWriter();Svg.write(back,svg,false);ok(svg.toString().contains("fill=\"#123456\""));}}
        Document gap=doc(line(new V(0,0),new V(10,0)),line(new V(10,0),new V(10,10)),line(new V(10,10),new V(0,10)),line(new V(0,10),new V(0,.02)));fail(()->PathEditing.fillBoundary(gap,0,Arrays.asList(0,1,2,3),.001,0xff123456));ok(PathEditing.fillBoundary(gap,0,Arrays.asList(0,1,2,3),.03,0xff123456).layers.get(0).shapes.get(0).curves.size()==5);fail(()->PathEditing.fillBoundary(gap,0,Arrays.asList(0,0),.01,0xff123456));fail(()->PathEditing.fillBoundary(gap,0,Arrays.asList(0,2,1,3),.01,0xff123456));
        System.out.println("PASS PathEditingGate: "+checks+" checks (scissors, contour protection, connected boundary fill)");
    }
}
