package com.vectordraw.core;
import java.io.*;
import java.util.*;
import static com.vectordraw.core.Document.*;
import static com.vectordraw.core.Geometry.*;
public final class ManualDrawingGate {
    private static int checks;
    private static void check(boolean b){checks++;if(!b)throw new AssertionError("Manual drawing check "+checks);}
    private static V v(double x,double y){return new V(x,y);}
    private static Brush.Sample sample(double x,double y,double pressure){return new Brush.Sample(v(x,y),pressure);}
    private static void connected(Shape s){for(int i=1;i<s.curves.size();i++)check(s.curves.get(i-1).d.distance(s.curves.get(i).a)<1e-8);if(s.closed)check(s.curves.get(0).a.distance(s.curves.get(s.curves.size()-1).d)<1e-8);}
    public static void main(String[] args)throws Exception{
        int ink=0x80445566;
        for(Brush.Tip tip:Brush.Tip.values()){
            Shape dot=Brush.stroke(tip,Arrays.asList(sample(10,10,1)),2,ink,.01);check(dot.closed&&dot.fill==ink&&dot.stroke==0);connected(dot);
            Shape low=Brush.stroke(tip,Arrays.asList(sample(0,0,.1),sample(30,0,.1)),2,ink,.01),high=Brush.stroke(tip,Arrays.asList(sample(0,0,1),sample(30,0,1)),2,ink,.01);connected(low);connected(high);
            if(tip==Brush.Tip.TECHNICAL)check(!high.closed&&high.stroke==ink&&high.width==2);else{check(high.closed&&high.fill==ink&&high.stroke==0);check(high.bounds().maxY>low.bounds().maxY);}
        }
        Random r=new Random(4004);
        for(int n=0;n<500;n++){List<Brush.Sample> samples=new ArrayList<>();for(int i=0;i<25;i++)samples.add(sample(i*.75,10+3*Math.sin(i*.18+n),r.nextDouble()));for(Brush.Tip tip:Brush.Tip.values()){Shape s=Brush.stroke(tip,samples,.1+r.nextDouble()*3,ink,.01);connected(s);check(s.curves.size()<100);}}
        Shape line=Shape.poly(Arrays.asList(v(0,10),v(100,10)),false,ink,0,2);
        Document d=Document.fresh(false).shape(0,-1,line);Document trim=ManualEdit.erase(d,0,Collections.singletonList(v(50,10)),4,.001,false);
        check(trim.layers.get(0).shapes.size()==2);check(d.layers.get(0).shapes.get(0)==line);
        Shape left=trim.layers.get(0).shapes.get(0),right=trim.layers.get(0).shapes.get(1);check(left.curves.get(0).a.distance(v(0,10))<1e-8);check(right.curves.get(right.curves.size()-1).d.distance(v(100,10))<1e-8);check(Math.abs(left.curves.get(left.curves.size()-1).d.x-45)<.003);check(Math.abs(right.curves.get(0).a.x-55)<.003);connected(left);connected(right);
        check(ManualEdit.erase(d,0,Collections.singletonList(v(50,40)),4,.001,false)==d);
        check(ManualEdit.erase(d,0,Arrays.asList(v(50,0),v(50,20)),4,.001,true).layers.get(0).shapes.isEmpty());
        for(int i=0;i<300;i++){double x=20+60*r.nextDouble(),radius=.1+3*r.nextDouble();Document cut=ManualEdit.erase(d,0,Arrays.asList(v(x,-10),v(x,30)),radius,.001,false);check(cut.layers.get(0).shapes.size()==2);for(Shape s:cut.layers.get(0).shapes)for(Cubic c:s.curves){for(int k=0;k<=4;k++)check(Math.abs(c.at(k/4.0).x-x)>=radius+1-1e-8);}}
        Cubic curve=new Cubic(v(0,0),v(25,60),v(75,60),v(100,0));Document curved=Document.fresh(false).shape(0,-1,new Shape(Arrays.asList(curve),false,ink,0,1));Document ccut=ManualEdit.erase(curved,0,Arrays.asList(v(50,45)),3,.001,false);check(ccut.layers.get(0).shapes.size()==2);for(Shape s:ccut.layers.get(0).shapes){connected(s);for(Cubic c:s.curves)check(c.at(.5).distance(v(50,45))>=3.5);}
        Shape square=new Outline(Outline.Kind.SQUARE,v(20,20),10,10,0,4).stamp(0xff000000,1);Document filled=Document.fresh(false).shape(0,-1,square);check(ManualEdit.contains(square,v(20,20)));check(!ManualEdit.contains(square,v(2,2)));Document recolor=ManualEdit.fill(filled,0,v(20,20),ink,0);check(recolor.layers.get(0).shapes.get(0).fill==ink);check(recolor.layers.get(0).shapes.get(0).curves.equals(square.curves));check(ManualEdit.erase(recolor,0,Arrays.asList(v(20,20)),2,.001,false)==recolor);check(ManualEdit.erase(recolor,0,Arrays.asList(v(20,20)),2,.001,true).layers.get(0).shapes.isEmpty());
        Shape near=Shape.poly(Arrays.asList(v(0,0),v(10,0),v(10,10),v(0,10),v(0,.1)),false,ink,0,.5);Document open=Document.fresh(false).shape(0,-1,near);check(ManualEdit.fill(open,0,v(5,5),ink,.05)==open);Document closed=ManualEdit.fill(open,0,v(5,5),ink,.2);check(closed.layers.get(0).shapes.get(0).closed);check(ManualEdit.contains(closed.layers.get(0).shapes.get(0),v(5,5)));
        Document stacked=LayerOps.add(recolor,0,"Top").shape(1,-1,square);Document changed=ManualEdit.fill(stacked,1,v(20,20),0xffaabbcc,0);check(changed.layers.get(0)==stacked.layers.get(0));Document locked=stacked.layer(1,new Layer("Top",true,true,stacked.layers.get(1).shapes));try{ManualEdit.erase(locked,1,Arrays.asList(v(20,20)),2,.001,true);throw new AssertionError("Locked erase accepted");}catch(IllegalStateException expected){checks++;}try{ManualEdit.fill(locked,1,v(20,20),ink,0);throw new AssertionError("Locked fill accepted");}catch(IllegalStateException expected){checks++;}
        ByteArrayOutputStream b=new ByteArrayOutputStream();Codec.write(changed,b);Document reopened=Codec.read(new ByteArrayInputStream(b.toByteArray()));check(reopened.layers.get(1).shapes.get(0).fill==0xffaabbcc);StringWriter svg=new StringWriter();Svg.write(reopened,svg,false);check(svg.toString().contains("fill=\"#aabbcc\""));
        System.out.println("PASS: "+checks+" manual drawing checks; 500 randomized pressure strokes per nib, opacity, cubic erasure, 300 randomized swept cuts, fill/closure, layer guards, native/SVG persistence.");
    }
}
