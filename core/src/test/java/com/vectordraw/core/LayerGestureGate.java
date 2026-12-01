package com.vectordraw.core;
import java.util.*;
import java.io.*;
import static com.vectordraw.core.Geometry.*;
import static com.vectordraw.core.Document.*;
public final class LayerGestureGate {
    static int checks;
    static void check(boolean b){checks++;if(!b)throw new AssertionError("Gesture check "+checks);}
    static void near(V a,V b){check(a.distance(b)<1e-8);}
    static void reject(Runnable r){try{r.run();throw new AssertionError("Invalid gesture accepted");}catch(IllegalArgumentException|IllegalStateException expected){checks++;}}
    public static void main(String[] args)throws Exception{
        Shape s=new Outline(Outline.Kind.LENS,new V(20,30),20,15,20,5).stamp(0xff112233,.5);
        Document base=LayerOps.add(Document.fresh(false).shape(0,-1,s),0,"Moving").shape(1,-1,s);
        base=base.layer(1,new Layer("Moving",true,false,base.layers.get(1).shapes,123));
        final Document original=base;Random r=new Random(5005);
        for(int i=0;i<2000;i++){
            V pivot=new V(r.nextDouble()*80,r.nextDouble()*80),a=new V(10,20),b=new V(40,25),mid=a.lerp(b,.5),shift=new V(r.nextDouble()*10-5,r.nextDouble()*10-5);
            double angle=r.nextDouble()*360-180,scale=.1+r.nextDouble()*5;
            V na=Outline.transform(mid.add(a.sub(mid).mul(scale)),mid,angle,shift),nb=Outline.transform(mid.add(b.sub(mid).mul(scale)),mid,angle,shift);
            LayerGesture g=LayerGesture.pinch(a,b,na,nb);near(g.map(a),na);near(g.map(b),nb);
            Document moved=g.apply(base,1);check(moved.layers.get(0)==base.layers.get(0));check(moved.layers.get(1).opacity==123);check(base.layers.get(1).shapes.get(0)==s);
            Shape out=moved.layers.get(1).shapes.get(0);check(out.closed&&out.stroke==s.stroke&&out.fill==s.fill);check(Math.abs(out.width-s.width*scale)<1e-10);
            for(int j=0;j<s.curves.size();j++){Cubic c=s.curves.get(j),d=out.curves.get(j);for(int k=0;k<=10;k++)near(g.map(c.at(k/10.)),d.at(k/10.));}
            LayerGesture inverse=LayerGesture.pinch(na,nb,a,b);Document back=inverse.apply(moved,1);for(int j=0;j<s.curves.size();j++)near(back.layers.get(1).shapes.get(0).curves.get(j).b,s.curves.get(j).b);
            V handle=pivot.add(new V(0,-10)),end=Outline.transform(handle,pivot,angle,new V(0,0));LayerGesture spin=LayerGesture.rotate(pivot,handle,end);near(spin.map(pivot),pivot);near(spin.map(handle),end);near(LayerGesture.move(pivot,a,na).map(pivot),pivot.add(na.sub(a)));
        }
        V p=new V(0,0),q=new V(1,0);LayerGesture move=LayerGesture.move(p,p,q);check(LayerGesture.move(p,p,p).apply(base,1)==base);
        reject(()->LayerGesture.pinch(p,p,p,q));reject(()->LayerGesture.pinch(p,q,p,p));reject(()->LayerGesture.rotate(p,p,q));
        reject(()->move.apply(original.layer(1,new Layer("Hidden",false,false,original.layers.get(1).shapes)),1));reject(()->move.apply(original.layer(1,new Layer("Locked",true,true,original.layers.get(1).shapes)),1));reject(()->move.apply(Document.fresh(false),0));reject(()->move.apply(Document.fresh(true),0));
        reject(()->LayerOps.transform(original.layer(1,new Layer("Hidden",false,false,original.layers.get(1).shapes)),1,p,0,q,1,false,false));
        Document dup=LayerOps.duplicate(base,1);Document transformed=move.apply(dup,2);check(transformed.layers.get(1)==base.layers.get(1));check(transformed.layers.get(2).opacity==123);near(transformed.layers.get(2).shapes.get(0).curves.get(0).a,s.curves.get(0).a.add(q));
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();Codec.write(transformed,bytes);Document reopened=Codec.read(new ByteArrayInputStream(bytes.toByteArray()));check(reopened.layers.size()==3);near(reopened.layers.get(2).shapes.get(0).curves.get(0).a,s.curves.get(0).a.add(q));
        // New stencils: expected topology, independent of the earlier randomized suites.
        check(Outline.Kind.values().length==28);
        for(Outline.Kind kind:Outline.Kind.values()){Outline g=new Outline(kind,p,40,20,0,5);for(int j=1;j<g.curves.size();j++)near(g.curves.get(j-1).d,g.curves.get(j).a);if(g.closed)near(g.curves.get(0).a,g.curves.get(g.curves.size()-1).d);}
        check(new Outline(Outline.Kind.QUARTER_ARC,p,40,20,0,5).curves.size()==1);check(new Outline(Outline.Kind.OCTAGON,p,40,20,0,5).curves.size()==8);
        System.out.println("PASS: "+checks+" layer gesture checks; 2,000 randomized transforms, inverse, fixed pivot, layer isolation, invalid gestures, duplicate/persistence and outline topology.");
    }
}
