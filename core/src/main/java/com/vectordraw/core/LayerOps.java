package com.vectordraw.core;

import java.util.*;
import static com.vectordraw.core.Document.*;
import static com.vectordraw.core.Geometry.*;

/** Atomic layer operations. Index zero is bottom; paths retain their original paint and order. */
public final class LayerOps {
    private LayerOps() {}
    private static Layer editable(Document d,int i){Layer l=d.layers.get(i);if(l.locked)throw new IllegalStateException("Unlock layer first");return l;}
    public static Document add(Document d,int above,String name){List<Layer> q=new ArrayList<>(d.layers);q.add(above+1,new Layer(name,true,false,Collections.emptyList()).grouping(d.layers.get(above).groups));return d.layers(q);}
    public static Document move(Document d,int from,int to){List<Layer> q=new ArrayList<>(d.layers);Layer l=q.remove(from);q.add(to,l);return d.layers(q);}
    public static Document duplicate(Document d,int i){Layer l=d.layers.get(i);List<Layer> q=new ArrayList<>(d.layers);String name=l.name.substring(0,Math.min(93,l.name.length()))+" copy";q.add(i+1,new Layer(name,l.visible,false,l.shapes,l.opacity,l.blend,l.groups,l.clip));return d.layers(q);}
    public static Document clear(Document d,int i){return d.layer(i,editable(d,i).shapes(Collections.emptyList()));}
    public static Document delete(Document d,int i){editable(d,i);if(d.layers.size()==1)throw new IllegalStateException("Keep at least one layer");List<Layer> q=new ArrayList<>(d.layers);q.remove(i);return d.layers(q);}
    private static Document merge(Document d,int bottom,int top){List<Layer> q=new ArrayList<>(d.layers);List<Shape> shapes=new ArrayList<>();for(int i=bottom;i<=top;i++){Layer l=editable(d,i);if(!l.visible)throw new IllegalStateException("Show layers before merging");if(l.clip!=null||!l.groups.equals(q.get(bottom).groups))throw new IllegalStateException("Release clipping and use layers in the same folder before merging");if(l.blend!=Composition.NORMAL)throw new IllegalStateException("Set blend mode to Normal before merging to preserve appearance");if(l.opacity!=255)throw new IllegalStateException("Set layer opacity to 100% before merging to preserve appearance");shapes.addAll(l.shapes);}Layer l=q.get(bottom);q.subList(bottom,top+1).clear();q.add(bottom,new Layer(l.name,true,false,shapes).grouping(l.groups));return d.layers(q);}
    public static Document mergeDown(Document d,int i){if(i==0)throw new IllegalStateException("No layer below");return merge(d,i-1,i);}
    public static int firstVisible(Document d){for(int i=0;i<d.layers.size();i++)if(d.layers.get(i).visible)return i;throw new IllegalStateException("No visible layers");}
    public static Document mergeVisible(Document d){int first=firstVisible(d),last=first;for(int i=first+1;i<d.layers.size();i++)if(d.layers.get(i).visible)last=i;if(first==last)throw new IllegalStateException("At least two visible layers required");for(int i=first;i<=last;i++)if(!d.layers.get(i).visible)throw new IllegalStateException("Visible layers must be adjacent; move hidden layers outside the merge range");return merge(d,first,last);}
    public static Document transform(Document d,int i,V pivot,double degrees,V shift,double factor,boolean flipX,boolean flipY){Layer l=editable(d,i);if(!l.visible)throw new IllegalStateException("Show layer before transforming");if(!Double.isFinite(factor)||factor<=0||factor>1000)throw new IllegalArgumentException("Invalid scale");List<Shape> out=new ArrayList<>();java.util.function.Function<Cubic,Cubic> transform=c->{V[] points={c.a,c.b,c.c,c.d};for(int k=0;k<4;k++){V p=points[k].sub(pivot);points[k]=Outline.transform(pivot.add(new V(p.x*factor*(flipX?-1:1),p.y*factor*(flipY?-1:1))),pivot,degrees,shift);}return new Cubic(points[0],points[1],points[2],points[3]);};for(Shape s:l.shapes)out.add(s.map(transform,s.width*factor));Layer next=l.shapes(out);if(l.clip!=null)next=next.clipping(l.clip.map(transform,l.clip.width));return d.layer(i,next);}
    public static Document transfer(Document d,int from,int shape,int to,boolean copy){Layer src=editable(d,from),dst=editable(d,to);if(!src.visible||!dst.visible)throw new IllegalStateException("Both layers must be visible");if(from==to&&!copy)throw new IllegalArgumentException("Choose another layer");Shape s=src.shapes.get(shape);Document next=copy?d:d.shape(from,shape,null);return next.shape(to,-1,s);}
}
