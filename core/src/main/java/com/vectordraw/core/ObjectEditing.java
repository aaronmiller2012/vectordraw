package com.vectordraw.core;

import java.util.ArrayList;
import java.util.List;
import static com.vectordraw.core.Document.*;
import static com.vectordraw.core.Geometry.*;

/** Whole-object operations: immutable revisions, exact transforms and stable paint order. */
public final class ObjectEditing {
    private ObjectEditing() {}
    private static Layer editable(Document d,int li,int si){
        Layer l=d.layers.get(li);String blocked=ToolSettings.blocked(l,true);
        if(blocked!=null)throw new IllegalStateException(blocked);
        if(si<0||si>=l.shapes.size())throw new IllegalArgumentException("Selection expired");
        return l;
    }
    /** Preview owns only immutable source identity and start point; it never mutates the document. */
    public static final class Move {
        private final Document base;private final int layer,shape;private final V start;
        private Move(Document base,int layer,int shape,V start){this.base=base;this.layer=layer;this.shape=shape;this.start=start;}
        public V delta(V current){return current.sub(start);}
        public Document finish(Document current,V end){
            if(current!=base)throw new IllegalStateException("Drawing changed during object move");
            V shift=delta(end);return transform(base,layer,shape,new V(0,0),0,shift,false);
        }
    }
    /** A drag must start on the currently selected, editable painted object. */
    public static Move beginMove(Document d,SelectionState selection,V start,double radius){
        if(!selection.valid(d)||ToolSettings.blocked(d.layers.get(selection.layer()),true)!=null)return null;
        ContourEditing.Pick hit=ContourEditing.pickObject(d,start,radius);
        if(hit==null||hit.layer!=selection.layer()||hit.shape!=selection.shape()||hit.offset.distance(selection.offset())>1e-8)return null;
        return new Move(d,hit.layer,hit.shape,start);
    }
    public static Document duplicate(Document d,int li,int si){return d.shape(li,-1,editable(d,li,si).shapes.get(si));}
    public static Document delete(Document d,int li,int si){editable(d,li,si);return d.shape(li,si,null);}
    public static Document arrange(Document d,int li,int si,int to){
        Layer l=editable(d,li,si);if(to<0||to>=l.shapes.size())throw new IllegalArgumentException("Invalid paint order");
        if(si==to)return d;
        List<Shape> next=new ArrayList<>(l.shapes);next.add(to,next.remove(si));return d.layer(li,l.shapes(next));
    }
    public static Document transform(Document d,int li,int si,V pivot,double degrees,V shift,boolean copy){
        return transform(d,li,si,pivot,degrees,1,shift,copy);
    }
    /** Uniform scaling preserves editable text frames and circular gradients. Stroke width stays fixed. */
    public static Document transform(Document d,int li,int si,V pivot,double degrees,double factor,V shift,boolean copy){
        Shape s=editable(d,li,si).shapes.get(si);
        if(!Double.isFinite(factor)||factor<.01||factor>100)throw new IllegalArgumentException("Scale must be 1–10000%");
        if(!Double.isFinite(degrees))throw new IllegalArgumentException("Invalid rotation");
        if(factor==1&&degrees%360==0&&shift.x==0&&shift.y==0)return copy?d.shape(li,-1,s):d;
        if(factor==1)return d.shape(li,copy?-1:si,Outline.transform(s,pivot,degrees,shift));
        return d.shape(li,copy?-1:si,s.map(c->new Cubic(map(c.a,pivot,degrees,factor,shift),map(c.b,pivot,degrees,factor,shift),map(c.c,pivot,degrees,factor,shift),map(c.d,pivot,degrees,factor,shift)),s.width));
    }
    static V map(V p,V pivot,double degrees,double factor,V shift){return Outline.transform(pivot.add(p.sub(pivot).mul(factor)),pivot,degrees,shift);}
    /** The transform a move/rotate/scale applies, for Repeat last; same mapping as {@link #transform}. */
    public static Construction.Transform similarity(V pivot,double degrees,double factor,V shift){
        return new Construction.Transform(pivot,shift,degrees,factor,false,false);
    }
    /**
     * Any construction transform (mirror, two-point alignment, repeat last) on one selected object. The copy is appended above
     * the layer's artwork. Stroke width stays fixed, as in {@link #transform}. The transform becomes the document's last.
     */
    public static Document apply(Document d,int li,int si,Construction.Transform t,boolean copy){
        Shape s=editable(d,li,si).shapes.get(si);
        Shape n=s.map(c->new Cubic(t.map(c.a),t.map(c.b),t.map(c.c),t.map(c.d)),s.width);
        return d.shape(li,copy?-1:si,n).construction(d.construction.last(t));
    }
    /** Reflect the selected object across the infinite line through a and b. */
    public static Document mirror(Document d,int li,int si,V a,V b,boolean copy){
        return apply(d,li,si,Construction.mirror(a,b),copy);
    }
    /** Move source points a, b of the selected object onto targets c, e; resize allows uniform scale. */
    public static Document alignPoints(Document d,int li,int si,V a,V b,V c,V e,boolean resize,boolean copy){
        return apply(d,li,si,Construction.align(a,b,c,e,resize),copy);
    }
}
