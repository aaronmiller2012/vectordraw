package com.vectordraw.core;

import java.util.*;
import static com.vectordraw.core.Document.*;
import static com.vectordraw.core.Geometry.*;
import static com.vectordraw.core.ContextTools.Command;

public final class ObjectEditingGate {
    private static int checks;
    private static void ok(boolean pass){checks++;if(!pass)throw new AssertionError("Object editing check "+checks);}
    private static void reject(Runnable r){try{r.run();}catch(IllegalArgumentException|IllegalStateException expected){checks++;return;}throw new AssertionError("Expected rejection at "+checks);}
    private static Shape box(double x,double y,double w,double h,int stroke,int fill){return Shape.poly(Arrays.asList(new V(x,y),new V(x+w,y),new V(x+w,y+h),new V(x,y+h)),true,stroke,fill,.5);}
    private static Document doc(Shape... s){return Document.fresh(false).layer(0,new Layer("Art",true,false,Arrays.asList(s)));}
    private static boolean isHit(Document d,V p,int layer,int shape){ContourEditing.Pick hit=ContourEditing.pickObject(d,p,.05);return hit!=null&&hit.layer==layer&&hit.shape==shape&&hit.segment==-1&&hit.point==-1;}
    private static boolean enabled(List<ContextTools.Action> actions,Command c){for(ContextTools.Action a:actions)if(a.command==c)return a.enabled;return false;}
    public static void main(String[] args){
        int ink=0xff213345;Shape back=box(0,0,50,50,0,ink),front=box(10,10,20,20,0,ink),outline=box(55,55,10,10,ink,0);
        Document base=doc(back,front,outline);
        ok(isHit(base,new V(15,15),0,1));ok(isHit(base,new V(5,5),0,0));ok(isHit(base,new V(55,60),0,2));ok(ContourEditing.pickObject(base,new V(60,60),.05)==null);
        ok(ContourEditing.pickObject(doc(box(0,0,30,30,0,0)),new V(0,0),.05)==null);
        Shape ring=new Shape(Arrays.asList(back.contours.get(0),front.contours.get(0)),FillRule.EVEN_ODD,0,ink,.5);
        ok(ContourEditing.pickObject(doc(ring),new V(15,15),.05)==null);ok(isHit(doc(ring),new V(5,5),0,0));ok(isHit(doc(back,ring),new V(15,15),0,0));
        Document stacked=base.layers(Arrays.asList(base.layers.get(0),new Layer("Top",true,false,Collections.singletonList(front))));
        ok(isHit(stacked,new V(15,15),1,0));
        for(Layer unavailable:Arrays.asList(stacked.layers.get(1).metadata("Top",false,false),stacked.layers.get(1).metadata("Top",true,true),stacked.layers.get(1).appearance(0,Composition.NORMAL))){Document d=stacked.layer(1,unavailable);ok(isHit(d,new V(15,15),0,1));reject(()->ObjectEditing.duplicate(d,1,0));}
        Document clipped=stacked.layer(1,stacked.layers.get(1).clipping(box(10,10,3,3,0,ink)));
        ok(isHit(clipped,new V(15,15),0,1));ok(isHit(clipped,new V(11,11),1,0));reject(()->ObjectEditing.delete(clipped,1,0));
        SelectionState selection=new SelectionState();selection.pickObject(base,new V(15,15),.1);ok(selection.valid(base)&&selection.shape()==1&&selection.segment()==-1);
        ObjectEditing.Move move=ObjectEditing.beginMove(base,selection,new V(15,15),.1);ok(move!=null);ok(ObjectEditing.beginMove(base,selection,new V(5,5),.1)==null);
        ok(move.delta(new V(20,22)).distance(new V(5,7))==0);ok(base.layers.get(0).shapes.get(1)==front);ok(move.finish(base,new V(15,15))==base);
        Document moved=move.finish(base,new V(20,22));ok(moved.layers.get(0).shapes.get(0)==back);ok(moved.layers.get(0).shapes.get(1).bounds().minX==15);ok(moved.layers.get(0).shapes.get(1).bounds().minY==17);
        reject(()->move.finish(moved,new V(20,22)));selection.onCommit(base,moved,true);ok(selection.valid(moved));
        selection.pickObject(clipped,new V(11,11),.1);ok(ObjectEditing.beginMove(clipped,selection,new V(11,11),.1)==null);
        Document dup=ObjectEditing.duplicate(base,0,1);ok(dup.layers.get(0).shapes.size()==4&&dup.layers.get(0).shapes.get(3)==front);
        Document arranged=ObjectEditing.arrange(base,0,1,0);ok(arranged.layers.get(0).shapes.get(0)==front&&arranged.layers.get(0).shapes.get(1)==back);ok(ObjectEditing.arrange(base,0,1,1)==base);reject(()->ObjectEditing.arrange(base,0,1,3));
        ok(ObjectEditing.delete(base,0,1).layers.get(0).shapes.size()==2);ok(ObjectEditing.transform(base,0,1,new V(0,0),360,new V(0,0),false)==base);reject(()->ObjectEditing.transform(base,0,1,new V(0,0),Double.NaN,new V(0,0),false));
        EditorHistory history=new EditorHistory(10,0);history.record(base,moved);ok(history.step(moved,true)==base);ok(history.step(base,false)==moved);history.record(moved,moved);ok(history.canUndo());
        Shape motif=box(1,1,5,5,0,ink);Document repeated=Document.fresh(true).shape(0,-1,motif);selection.pickObject(repeated,new V(43,3),.1);ok(selection.valid(repeated)&&selection.offset().distance(new V(40,0))==0);ObjectEditing.Move repeatMove=ObjectEditing.beginMove(repeated,selection,new V(43,3),.1);ok(repeatMove!=null);ok(repeatMove.finish(repeated,new V(44,5)).layers.get(0).shapes.get(0).bounds().minX==2);
        ok(!EditorModes.fingerPans("Select",false));ok(WorkspaceLayout.activeRail("Select","Select"));ok(!WorkspaceLayout.activeRail("Select","Nodes"));
        for(int i=0;i<16;i++){boolean selected=(i&1)!=0,blocked=(i&2)!=0,repeat=(i&4)!=0;List<ContextTools.Action> actions=ContextTools.actions("Select",0,selected,false,blocked,repeat);ok(enabled(actions,Command.MOVE_OBJECT)==(selected&&!blocked));ok(enabled(actions,Command.DUPLICATE_OBJECT)==(selected&&!blocked));ok(enabled(actions,Command.CLEAR_SELECTION)==selected);ok(enabled(actions,Command.PICK)==(!selected&&!repeat));}
        Random rng=new Random(2801);for(int i=0;i<500;i++){double x=5+rng.nextDouble()*20,y=5+rng.nextDouble()*20,w=1+rng.nextDouble()*20,h=1+rng.nextDouble()*20;Shape s=box(x,y,w,h,ink,ink);Document d=doc(s);V center=new V(x+w/2,y+h/2);selection.pickObject(d,center,.01);ok(selection.valid(d));ObjectEditing.Move m=ObjectEditing.beginMove(d,selection,center,.01);ok(m!=null);double dx=rng.nextDouble()*5,dy=rng.nextDouble()*5;Document n=m.finish(d,center.add(new V(dx,dy)));ok(Math.abs(n.layers.get(0).shapes.get(0).bounds().minX-x-dx)<1e-8);ok(Math.abs(n.layers.get(0).shapes.get(0).bounds().minY-y-dy)<1e-8);ok(d.layers.get(0).shapes.get(0)==s);}
        System.out.println("ObjectEditingGate PASS: "+checks+" checks");
    }
}
