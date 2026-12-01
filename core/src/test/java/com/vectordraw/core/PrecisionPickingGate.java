package com.vectordraw.core;
import java.util.*;
import static com.vectordraw.core.Geometry.*;
import static com.vectordraw.core.Document.*;
public final class PrecisionPickingGate {
    private static int checks;
    static void check(boolean b){checks++;if(!b)throw new AssertionError("Precision picking check "+checks);}
    static void near(V a,V b,double tol){check(a.distance(b)<=tol);}
    static void reject(Runnable r){try{r.run();throw new AssertionError("Expected rejection");}catch(IllegalArgumentException|IllegalStateException expected){checks++;}}
    static Shape line(V a,V b){return Shape.poly(Arrays.asList(a,b),false,0xff000000,0,1);}
    public static void main(String[] args)throws Exception{
        V o=new V(0,0),p=new V(10,0),q=new V(20,5);Shape a=line(o,p),b=line(p,q);Document d=Document.fresh(false).shape(0,-1,a).shape(0,-1,b);
        check(PointPicking.nearest(new V(2,0),Arrays.asList(o,p),1)==null);check(PointPicking.nearest(new V(2,0),Arrays.asList(o,p),2)==o);check(PointPicking.anchors(new V(9.99,0),d.layers.get(0).shapes,.02)==p);
        PointPicking.Alignment start=new PointPicking.Alignment(d,0),one=start.add(o);check(start.points.isEmpty());reject(()->one.add(o));reject(()->one.transform(false));check(!one.valid(d.paper(40,40),0));
        reject(()->new PointPicking.Alignment(Document.fresh(true),0));reject(()->new PointPicking.Alignment(d.layer(0,d.layers.get(0).metadata("Locked",true,true)),0));
        Random random=new Random(9009);
        for(int i=0;i<2000;i++){
            double x=10+random.nextDouble()*50,y=10+random.nextDouble()*50,angle=random.nextDouble()*360,k=.1+random.nextDouble()*3;
            V dst=new V(x,y),other=Outline.transform(dst.add(new V(10*k,0)),dst,angle,o);
            PointPicking.Alignment ready=start.add(o).add(p).add(dst).add(other);Construction.Transform t=ready.transform(true);near(t.map(o),dst,1e-9);near(t.map(p),other,1e-9);check(start.points.isEmpty());check(ready.valid(d,0));
            Document copy=t.apply(d,0,true);check(copy.layers.get(0)==d.layers.get(0));near(copy.layers.get(1).shapes.get(0).curves.get(0).d,other,1e-9);
            double theta=(random.nextDouble()-.5)*2.8;V target=new V(10+10*Math.cos(theta),10*Math.sin(theta));Shape smooth=Construction.joinSmooth(a,line(p,target),.001);Cubic l=smooth.curves.get(0),r=smooth.curves.get(1);V u=l.d.sub(l.c),v=r.b.sub(r.a);near(l.d,r.a,0);near(l.a,o,0);near(r.d,target,0);check(Math.abs(u.x*v.y-u.y*v.x)<1e-8);check(u.x*v.x+u.y*v.y>0);check(Math.abs(Math.hypot(u.x,u.y)-10.0/3)<1e-9);check(Math.abs(Math.hypot(v.x,v.y)-10.0/3)<1e-9);
        }
        reject(()->start.add(o).add(p).add(o).add(q).transform(false));reject(()->Construction.joinSmooth(a,line(p,o),0));
        Document joined=Construction.join(d,0,0,1,0,true);check(joined.layers.get(0).shapes.size()==1);check(d.layers.get(0).shapes.size()==2);
        Shape triangle=Shape.poly(Arrays.asList(o,new V(10,0),new V(10,10)),true,0xff000000,0,1);
        Intersections.Result implicit=Intersections.find(triangle,line(new V(4,5),new V(6,5)),.001);check(!implicit.incomplete&&implicit.points.size()==1);near(implicit.points.get(0),new V(5,5),.001);
        StencilLibrary empty=new StencilLibrary(), library=empty.add("Triangle",triangle);check(empty.entries().isEmpty());check(library.entries().size()==1);
        java.io.ByteArrayOutputStream buffer=new java.io.ByteArrayOutputStream();library.write(buffer);StencilLibrary loaded=StencilLibrary.read(new java.io.ByteArrayInputStream(buffer.toByteArray()));check(loaded.entries().get(0).name.equals("Triangle"));check(loaded.activate(0).curves.size()==3);check(loaded.remove(0).entries().isEmpty());check(loaded.entries().size()==1);
        buffer.reset();Codec.write(d,buffer);try{StencilLibrary.read(new java.io.ByteArrayInputStream(buffer.toByteArray()));throw new AssertionError("Artwork accepted as library");}catch(java.io.IOException expected){checks++;}
        System.out.println("PASS: "+checks+" precision picking checks; 2,000 alignment and tangent joins, stale session guards, nearest anchors and implicit closing-edge intersections.");
    }
}
