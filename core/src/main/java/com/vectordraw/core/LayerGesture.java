package com.vectordraw.core;

import static com.vectordraw.core.Geometry.*;
import static com.vectordraw.core.Document.*;

/** Immutable similarity transform calculated from initial touch positions, never accumulated per frame. */
public final class LayerGesture {
    public final V pivot,shift;
    public final double angle,scale;
    private LayerGesture(V pivot,V shift,double angle,double scale){this.pivot=pivot;this.shift=shift;this.angle=angle;this.scale=scale;}
    public static LayerGesture move(V pivot,V from,V to){return new LayerGesture(pivot,to.sub(from),0,1);}
    public static LayerGesture rotate(V pivot,V from,V to){
        if(from.distance(pivot)<1e-8||to.distance(pivot)<1e-8)throw new IllegalArgumentException("Rotation handle too close to pivot");
        return new LayerGesture(pivot,new V(0,0),delta(from.sub(pivot),to.sub(pivot)),1);
    }
    public static LayerGesture pinch(V a,V b,V na,V nb){
        double d=a.distance(b),nd=na.distance(nb);
        if(d<1e-8||nd<1e-8)throw new IllegalArgumentException("Touch points too close");
        double factor=nd/d;
        if(!Double.isFinite(factor)||factor<.001||factor>1000)throw new IllegalArgumentException("Scale outside gesture range");
        V center=a.lerp(b,.5);
        return new LayerGesture(center,na.lerp(nb,.5).sub(center),delta(b.sub(a),nb.sub(na)),factor);
    }
    private static double delta(V a,V b){return Math.toDegrees(Math.atan2(a.x*b.y-a.y*b.x,a.x*b.x+a.y*b.y));}
    public V map(V p){return Outline.transform(pivot.add(p.sub(pivot).mul(scale)),pivot,angle,shift);}
    public boolean identity(){return angle==0&&scale==1&&shift.x==0&&shift.y==0;}
    public Document apply(Document d,int index){
        if(d.repeat)throw new IllegalStateException("Direct layer transforms require a manual drawing");
        Layer l=d.layers.get(index);if(l.locked||!l.visible||l.shapes.isEmpty())throw new IllegalStateException("Choose a visible, unlocked layer with artwork");
        if(identity())return d;
        return LayerOps.transform(d,index,pivot,angle,shift,scale,false,false);
    }
    public static V center(Document d,int index){
        Layer l=d.layers.get(index);if(l.shapes.isEmpty())return new V(d.x()+d.width()/2,d.y()+d.height()/2);
        Bounds b=new Bounds();for(Shape s:l.shapes){Bounds q=s.bounds();b.add(new V(q.minX,q.minY));b.add(new V(q.maxX,q.maxY));}
        return new V((b.minX+b.maxX)/2,(b.minY+b.maxY)/2);
    }
}
