package com.vectordraw.core;
import static com.vectordraw.core.Document.*;
import static com.vectordraw.core.Geometry.*;

/** Session-local selection; owns hit identity and validates it against immutable document revisions. */
public final class SelectionState {
    private static final V ZERO=new V(0,0);
    private ContourEditing.Pick selected;
    public int layer(){return selected==null?-1:selected.layer;}
    public int shape(){return selected==null?-1:selected.shape;}
    public int contour(){return selected==null?-1:selected.contour;}
    public int segment(){return selected==null?-1:selected.segment;}
    public int point(){return selected==null?-1:selected.point;}
    public V offset(){return selected==null?ZERO:selected.offset;}
    public void clear(){selected=null;}
    public boolean valid(Document d){
        if(selected==null||!selected.valid(d))return false;
        if(selected.segment<0)return selected.point<0;
        return selected.point>=0&&selected.point<4&&selected.segment<d.layers.get(layer()).shapes.get(shape()).contours.get(contour()).curves.size();
    }
    public void pick(Document d,V p,double radius){selected=ContourEditing.pick(d,p,radius,valid(d)?selected:null);}
    public void pickObject(Document d,V p,double radius){selected=ContourEditing.pickObject(d,p,radius);}
    /** Explicit whole-object selection, including a canonical repeated instance. */
    public void selectObject(Document d,int li,int si,V offset){
        Layer l=d.layers.get(li);String blocked=ToolSettings.blocked(l,false);
        if(blocked!=null)throw new IllegalStateException(blocked);
        if(si<0||si>=l.shapes.size())throw new IllegalArgumentException("Selection expired");
        selected=ContourEditing.selection(li,si,0,d.repeat?java.util.Objects.requireNonNull(offset):ZERO);
    }
    /** Explicit disambiguation in manual documents; no geometry changes. */
    public void selectContour(Document d,int layer,int shape,int contour){
        if(d.repeat||layer<0||layer>=d.layers.size())throw new IllegalArgumentException("Select a manual drawing layer");
        Document.Layer l=d.layers.get(layer);String blocked=ToolSettings.blocked(l,true);if(blocked!=null)throw new IllegalStateException(blocked);
        if(shape<0||shape>=l.shapes.size()||contour<0||contour>=l.shapes.get(shape).contours.size())throw new IllegalArgumentException("Invalid path or contour number");
        selected=ContourEditing.selection(layer,shape,contour,ZERO);
    }
    /** Change contour within the selected object, preserving the repeated-instance offset.
     * A contour-only selection has no active segment or handle. Invalid requests are atomic.
     */
    public void selectSiblingContour(Document d,int contour){
        if(!valid(d))throw new IllegalStateException("Selection expired");
        if(contour<0||contour>=d.layers.get(layer()).shapes.get(shape()).contours.size())
            throw new IllegalArgumentException("Invalid contour number");
        selected=ContourEditing.selection(layer(),shape(),contour,offset());
    }
    public void onCommit(Document before,Document after,boolean retainNode){
        if(before.tile!=after.tile||!valid(after)||!valid(before)||!retainNode&&before.layers.get(layer()).shapes.get(shape())!=after.layers.get(layer()).shapes.get(shape()))clear();
    }
    public V handle(Document d){
        if(!valid(d)||segment()<0)throw new IllegalStateException("Select a node or handle");
        Cubic c=d.layers.get(layer()).shapes.get(shape()).contours.get(contour()).curves.get(segment());
        V p;switch(point()){case 0:p=c.a;break;case 1:p=c.b;break;case 2:p=c.c;break;default:p=c.d;}
        return p.add(offset());
    }
}
