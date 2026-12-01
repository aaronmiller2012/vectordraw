package com.vectordraw.core;
import java.util.*;
import java.io.*;
import static com.vectordraw.core.Document.*;
import static com.vectordraw.core.Geometry.*;

public final class ContourEditingGate {
    private static int checks;
    private static void ok(boolean b){checks++;if(!b)throw new AssertionError("Contour editing check "+checks);}
    private static void reject(Runnable r){try{r.run();}catch(IllegalArgumentException|IllegalStateException expected){checks++;return;}throw new AssertionError("Expected rejection");}
    private static Shape box(double x,double y,double w,double h,int fill){return Shape.poly(Arrays.asList(new V(x,y),new V(x+w,y),new V(x+w,y+h),new V(x,y+h)),true,0xff123456,fill,.5);}
    private static Shape first(Document d){return d.layers.get(0).shapes.get(0);}
    private static Document doc(Shape... s){return Document.fresh(false).layer(0,new Layer("Art",true,false,Arrays.asList(s)));}
    public static void main(String[] args)throws Exception{
        int paint=0xff987654;Shape outer=box(0,0,100,100,paint),inner=box(20,20,60,60,paint),extra=box(110,0,10,10,paint);Document base=doc(outer,inner,extra);
        Document made=ContourEditing.make(base,0,Arrays.asList(1,0),FillRule.EVEN_ODD);Shape compound=first(made);ok(made.layers.get(0).shapes.size()==2&&made.layers.get(0).shapes.get(1)==extra);ok(compound.contours.get(0)==outer.contours.get(0)&&compound.contours.get(1)==inner.contours.get(0));ok(!ManualEdit.contains(compound,new V(50,50)));ok(ManualEdit.contains(compound,new V(5,5)));ok(base.layers.get(0).shapes.size()==3);
        reject(()->ContourEditing.make(base,0,Arrays.asList(0,2),FillRule.EVEN_ODD));reject(()->ContourEditing.make(base,0,Arrays.asList(0,0),FillRule.EVEN_ODD));reject(()->ContourEditing.make(base,0,Collections.emptyList(),FillRule.EVEN_ODD));reject(()->ContourEditing.make(doc(outer,box(20,20,10,10,0)),0,Arrays.asList(0,1),FillRule.EVEN_ODD));reject(()->ContourEditing.make(made,0,Arrays.asList(0,1),FillRule.NON_ZERO));
        Document winding=ContourEditing.rule(made,0,0,FillRule.NON_ZERO);ok(ManualEdit.contains(first(winding),new V(50,50)));Document rev=ContourEditing.reverse(winding,0,0,1);ok(!ManualEdit.contains(first(rev),new V(50,50)));ok(first(rev).contours.get(0)==outer.contours.get(0));
        Document release=ContourEditing.release(made,0,0,true,0);ok(release.layers.get(0).shapes.size()==3&&first(release).fill==0&&release.layers.get(0).shapes.get(1).contours.get(0)==inner.contours.get(0));ok(first(ContourEditing.release(made,0,0,false,0)).fill==paint);reject(()->ContourEditing.release(base,0,0,true,0));
        Shape invisibleStroke=new Shape(compound.contours,compound.fillRule,0,paint,.5);reject(()->ContourEditing.release(doc(invisibleStroke),0,0,true,0));ok(first(ContourEditing.release(doc(invisibleStroke),0,0,true,0xff000000)).stroke==0xff000000);
        ContourEditing.Pick p=ContourEditing.pick(made,new V(20,20),.1,null);ok(p!=null&&p.contour==1&&p.segment==0&&p.point==0);ContourEditing.Pick e=ContourEditing.pick(made,new V(20,50),.1,null);ok(e!=null&&e.contour==1&&e.segment==-1);ok(ContourEditing.pick(made,new V(50,50),.1,null)==null);
        Shape moved=compound.editContour(p.contour,p.segment,p.point,new V(22,22));ok(moved.contours.get(0)==compound.contours.get(0));ok(moved.contours.get(1).curves.get(0).a.distance(new V(22,22))==0);
        Document locked=made.layer(0,made.layers.get(0).metadata("locked",true,true));ok(ContourEditing.pick(locked,new V(20,20),1,p)==null);reject(()->ContourEditing.reverse(locked,0,0,1));reject(()->ContourEditing.release(locked,0,0,true,0));ok(ContourEditing.pick(made.layer(0,made.layers.get(0).appearance(0,Composition.NORMAL)),new V(20,20),1,p)==null);
        Document outlines=doc(compound.withFill(0));Document cut=ContourEditing.cut(outlines,0,0,1,3.5);ok(cut.layers.get(0).shapes.size()==2&&first(cut).contours.get(0)==outer.contours.get(0));Shape open=cut.layers.get(0).shapes.get(1);ok(!open.closed&&open.curves.get(0).a.distance(new V(20,50))<1e-8&&open.curves.get(open.curves.size()-1).d.distance(new V(20,50))<1e-8);reject(()->ContourEditing.cut(made,0,0,1,.5));reject(()->ContourEditing.cut(doc(outer.withFill(0)),0,0,2,.5));
        ok(ContourEditing.outline(compound,1,0xff000000).contours.get(0)==inner.contours.get(0));ok(!ContourEditing.outline(compound,1,0xff000000).compound());
        Shape motif=new Shape(Arrays.asList(box(1,1,12,12,0).contours.get(0),box(4,4,4,4,0).contours.get(0)),FillRule.EVEN_ODD,0xff000000,0,.5);Document tiled=Document.fresh(true).shape(0,-1,motif);ContourEditing.Pick repeat=ContourEditing.pick(tiled,new V(44,4),.01,null);ok(repeat!=null&&repeat.contour==1&&repeat.offset.distance(new V(40,0))==0);
        // Controller uses the selection API rather than trying to assign to accessors.
        SelectionState selected=new SelectionState();
        reject(()->selected.selectSiblingContour(made,1));
        selected.pick(made,new V(20,20),.1);ok(selected.valid(made)&&selected.segment()>=0);
        selected.selectSiblingContour(made,0);ok(selected.valid(made)&&selected.contour()==0&&selected.segment()==-1&&selected.point()==-1);
        reject(()->selected.selectSiblingContour(made,2));ok(selected.contour()==0&&selected.valid(made));
        reject(()->selected.selectSiblingContour(locked,1));ok(selected.contour()==0);
        selected.pick(tiled,new V(44,4),.01);ok(selected.valid(tiled)&&selected.contour()==1&&selected.offset().distance(new V(40,0))==0);
        selected.selectSiblingContour(tiled,0);ok(selected.valid(tiled)&&selected.contour()==0&&selected.segment()==-1&&selected.point()==-1&&selected.offset().distance(new V(40,0))==0);
        selected.selectSiblingContour(tiled,1);ok(selected.valid(tiled)&&selected.offset().distance(new V(40,0))==0);
        reject(()->selected.selectSiblingContour(tiled,-1));ok(selected.contour()==1);
        selected.clear();reject(()->selected.selectSiblingContour(tiled,0));
        Cubic curve=new Cubic(new V(0,0),new V(0,100),new V(100,100),new V(100,0));Shape curved=new Shape(Collections.singletonList(curve),false,0xff000000,0,.5);Document curvedDoc=doc(curved);ok(ContourEditing.pick(curvedDoc,curve.at(.37),.1,null)!=null);ContourEditing.Pick handle=ContourEditing.pick(curvedDoc,curve.b,.1,ContourEditing.selection(0,0,0,new V(0,0)));ok(handle!=null&&handle.point==1);ok(ContourEditing.pick(curvedDoc,curve.b,.1,null)==null);
        Random rng=new Random(1201);for(int i=0;i<500;i++){
            double x=rng.nextDouble()*100,y=rng.nextDouble()*100,w=10+rng.nextDouble()*80,h=10+rng.nextDouble()*80;Shape a=box(x,y,w,h,paint),b=box(x+w*.25,y+h*.25,w*.5,h*.5,paint);Document d=ContourEditing.make(doc(a,b),0,Arrays.asList(0,1),FillRule.EVEN_ODD);Shape s=first(d);V hole=new V(x+w*.5,y+h*.5),edge=new V(x+w*.25,y+h*.5);ok(!ManualEdit.contains(s,hole));ContourEditing.Pick hit=ContourEditing.pick(d,edge,.001,null);ok(hit!=null&&hit.contour==1&&hit.segment==-1);Document r=ContourEditing.reverse(d,0,0,1);ok(!ManualEdit.contains(first(r),hole));ok(!ManualEdit.contains(first(ContourEditing.rule(r,0,0,FillRule.NON_ZERO)),hole));
            ByteArrayOutputStream out=new ByteArrayOutputStream();Codec.write(r,out);Document round=Codec.read(new ByteArrayInputStream(out.toByteArray()));ok(first(round).contours.size()==2&&!ManualEdit.contains(first(round),hole));StringWriter svg=new StringWriter();Svg.write(round,svg,false);ok(svg.toString().contains("fill-rule=\"evenodd\""));ok(svg.toString().split("M ",-1).length==3);
        }
        System.out.println("PASS ContourEditingGate: "+checks+" checks (selection, handles, repeated instances, make/release, fill rules, reverse, scissors, stencil, codec and SVG)");
    }
}
