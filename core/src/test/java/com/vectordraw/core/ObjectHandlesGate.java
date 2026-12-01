package com.vectordraw.core;
import java.util.*;
import static com.vectordraw.core.Document.*;
import static com.vectordraw.core.Geometry.*;
public final class ObjectHandlesGate {
    private static int checks;
    private static void ok(boolean c){checks++;if(!c)throw new AssertionError("Object handles check "+checks);}
    private static void near(V a,V b){ok(a.distance(b)<1e-7);}
    private static void near(double a,double b){ok(Math.abs(a-b)<1e-8);}
    private static void reject(Runnable r){try{r.run();}catch(IllegalArgumentException|IllegalStateException expected){checks++;return;}throw new AssertionError("Expected rejection at "+checks);}
    private static Shape box(double x,double y,double w,double h){return Shape.poly(Arrays.asList(new V(x,y),new V(x+w,y),new V(x+w,y+h),new V(x,y+h)),true,0xff121212,0xff123456,.5);}
    private static Document doc(Shape s){return Document.fresh(false).shape(0,-1,s);}
    private static Shape shape(Document d){return d.layers.get(0).shapes.get(0);}
    public static void main(String[] args){
        Shape s=box(10,20,30,40);Document d=doc(s);SelectionState sel=new SelectionState();V z=new V(0,0);sel.selectObject(d,0,0,z);
        ObjectHandles.Frame f=new ObjectHandles.Frame(s.bounds(),z,5,10);
        near(f.center,new V(25,40));near(f.corner(0),new V(10,20));near(f.rotation(),new V(25,10));ok(f.hit(f.center,2)==-1);
        ObjectHandles.Frame tiny=new ObjectHandles.Frame(box(10,20,.01,.01).bounds(),z,22,30);
        for(int i=0;i<4;i++){near(tiny.corner(i).distance(tiny.center),Math.hypot(22,22));ok(tiny.hit(tiny.corner(i),13)==i);}ok(tiny.hit(tiny.rotation(),13)==4);
        for(int i=0;i<4;i++){
            V touch=f.corner(i).add(new V(.25,-.5)),v=f.corner(i).sub(f.center);ObjectHandles.Drag drag=ObjectHandles.begin(d,sel,touch,5,10,2);ok(drag!=null);ok(drag.finish(d,touch)==d);
            V end=touch.add(v);ObjectHandles.Preview p=drag.preview(end);near(p.factor,2);near(p.degrees,0);near(p.map(f.center),f.center);
            Document scaled=drag.finish(d,end);near(shape(scaled).bounds().minX,-5);near(shape(scaled).bounds().maxY,80);near(shape(scaled).width,s.width);ok(shape(d)==s);reject(()->drag.finish(scaled,end));
            near(drag.preview(touch.sub(v.mul(2))).factor,.01);near(drag.preview(touch.add(v.mul(200))).factor,100);
        }
        V rot=f.rotation(),target=f.center.add(new V(f.center.y-rot.y,0));ObjectHandles.Drag rotation=ObjectHandles.begin(d,sel,rot,5,10,2);ok(rotation!=null);near(rotation.preview(target).degrees,90);Document turned=rotation.finish(d,target);near(shape(turned).curves.get(0).a,new V(45,25));near(shape(turned).width,.5);
        ok(ObjectHandles.begin(d,sel,f.center,5,10,2)==null);ok(ObjectHandles.begin(d.layer(0,d.layers.get(0).metadata("Art",true,true)),sel,rot,5,10,2)==null);ok(ObjectHandles.begin(d.layer(0,d.layers.get(0).clipping(box(0,0,80,80))),sel,rot,5,10,2)==null);
        reject(()->ObjectEditing.transform(d,0,0,z,0,0,z,false));reject(()->ObjectEditing.transform(d,0,0,z,0,Double.NaN,z,false));reject(()->ObjectEditing.transform(d,0,0,z,0,101,z,false));
        Shape hole=box(20,30,5,6);Shape compound=new Shape(Arrays.asList(s.contours.get(0),hole.contours.get(0)),FillRule.EVEN_ODD,s.stroke,s.fill,s.width);Shape enlarged=shape(ObjectEditing.transform(doc(compound),0,0,z,0,2,z,false));ok(enlarged.contours.size()==2&&enlarged.fillRule==FillRule.EVEN_ODD);near(enlarged.contours.get(1).curves.get(0).a,new V(40,60));
        RichStyle.Gradient g=new RichStyle.Gradient(true,new V(10,20),new V(40,20),new int[]{0xff000000,0xffffffff},new double[]{0,1});RichStyle.Text t=new RichStyle.Text("TEST",RichStyle.Font.SANS,10,0,z,new V(1,0),new V(0,1),Collections.emptyList());Shape rich=new Shape(s.contours,s.fillRule,s.stroke,s.fill,s.width,g,t);Shape r=shape(ObjectEditing.transform(doc(rich),0,0,z,90,2,new V(1,2),false));ok(r.gradient.radial);near(r.gradient.start,new V(-39,22));near(r.gradient.end,new V(-39,82));near(r.text.origin,new V(1,2));near(r.text.xAxis,new V(1,4));near(r.text.yAxis,new V(-1,2));ok(r.text.value.equals("TEST"));
        Document repeat=Document.fresh(true).shape(0,-1,box(1,1,5,5));V offset=new V(40,0);sel.selectObject(repeat,0,0,offset);ObjectHandles.Frame rf=new ObjectHandles.Frame(shape(repeat).bounds(),offset,1,2);V corner=rf.corner(2);ObjectHandles.Drag rd=ObjectHandles.begin(repeat,sel,corner,1,2,.5);ok(rd!=null);Shape rs=shape(rd.finish(repeat,corner.add(corner.sub(rf.center))));near(rs.bounds().minX,-1.5);near(rs.bounds().maxX,8.5);
        EditorHistory history=new EditorHistory(10,0);history.record(d,turned);ok(history.step(turned,true)==d);ok(history.step(d,false)==turned);
        Random rng=new Random(3201);for(int i=0;i<1000;i++){double x=rng.nextDouble()*100,y=rng.nextDouble()*100,w=.01+rng.nextDouble()*50,h=.01+rng.nextDouble()*50;Shape orig=box(x,y,w,h);Document base=doc(orig);sel.selectObject(base,0,0,z);ObjectHandles.Frame frame=new ObjectHandles.Frame(orig.bounds(),z,2,3);int k=i%5;V start=k==4?frame.rotation():frame.corner(k);ObjectHandles.Drag drag=ObjectHandles.begin(base,sel,start,2,3,.5);ok(drag!=null);V end=k==4?Outline.transform(start,frame.center,rng.nextDouble()*360,z):frame.center.add(start.sub(frame.center).mul(.1+rng.nextDouble()*5));ObjectHandles.Preview preview=drag.preview(end);Shape actual=shape(drag.finish(base,end));for(int j=0;j<orig.curves.size();j++){near(actual.curves.get(j).a,preview.map(orig.curves.get(j).a));near(actual.curves.get(j).d,preview.map(orig.curves.get(j).d));}ok(shape(base)==orig);}
        System.out.println("ObjectHandlesGate PASS: "+checks+" checks");
    }
}
