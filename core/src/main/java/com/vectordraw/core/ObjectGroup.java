package com.vectordraw.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import static com.vectordraw.core.Document.*;
import static com.vectordraw.core.Geometry.*;

/**
 * Several whole objects selected together. Members are identified by layer, paint index and the
 * immutable Shape instance, so any outside edit expires the group instead of retargeting it.
 * Every edit returns one new Document revision (one undo step) and the group that follows it.
 */
public final class ObjectGroup {
    public static final int MAX_OBJECTS=2000;
    private static final V ZERO=new V(0,0);
    private static final int SAMPLES=24;

    public static final class Ref {
        public final int layer,shape;final Shape identity;
        Ref(int layer,int shape,Shape identity){this.layer=layer;this.shape=shape;this.identity=identity;}
    }
    public static final class Result {
        public final Document document;public final ObjectGroup group;
        Result(Document document,ObjectGroup group){this.document=document;this.group=group;}
    }
    public enum Align {
        LEFT("Align left edges"),CENTER("Align horizontal centres"),RIGHT("Align right edges"),
        TOP("Align top edges"),MIDDLE("Align vertical centres"),BOTTOM("Align bottom edges"),
        DISTRIBUTE_X("Distribute centres horizontally"),DISTRIBUTE_Y("Distribute centres vertically");
        public final String label;Align(String label){this.label=label;}
    }

    private final List<Ref> refs;
    /** Repeat-cell origin the group is shown in; zero in manual documents. Geometry stays canonical. */
    public final V offset;

    private ObjectGroup(List<Ref> refs,V offset){
        this.refs=Collections.unmodifiableList(new ArrayList<>(refs));this.offset=offset;
    }

    /** Objects on editable layers whose outline enters the rectangle a–b (world coordinates). */
    public static ObjectGroup marquee(Document d,V a,V b,V offset){
        V o=offset==null?ZERO:offset;
        double minX=Math.min(a.x,b.x)-o.x,maxX=Math.max(a.x,b.x)-o.x,minY=Math.min(a.y,b.y)-o.y,maxY=Math.max(a.y,b.y)-o.y;
        List<Ref> found=new ArrayList<>();
        for(int li=0;li<d.layers.size();li++){
            Layer l=d.layers.get(li);if(ToolSettings.blocked(l,true)!=null)continue;
            for(int si=0;si<l.shapes.size();si++){
                Shape s=l.shapes.get(si);
                if(touches(s,minX,minY,maxX,maxY)){
                    if(found.size()>=MAX_OBJECTS)throw new IllegalArgumentException("Select at most "+MAX_OBJECTS+" objects");
                    found.add(new Ref(li,si,s));
                }
            }
        }
        return found.isEmpty()?null:new ObjectGroup(found,o);
    }

    /** Explicit membership, e.g. from a tap; pairs are {layer, shape}. */
    public static ObjectGroup of(Document d,List<int[]> members,V offset){
        List<Ref> found=new ArrayList<>();
        for(int[] m:members){
            if(m[0]<0||m[0]>=d.layers.size())throw new IllegalArgumentException("Selection expired");
            Layer l=d.layers.get(m[0]);String blocked=ToolSettings.blocked(l,true);if(blocked!=null)throw new IllegalStateException(blocked);
            if(m[1]<0||m[1]>=l.shapes.size())throw new IllegalArgumentException("Selection expired");
            boolean dup=false;for(Ref r:found)if(r.layer==m[0]&&r.shape==m[1])dup=true;
            if(!dup)found.add(new Ref(m[0],m[1],l.shapes.get(m[1])));
        }
        if(found.isEmpty())throw new IllegalArgumentException("Select at least one object");
        if(found.size()>MAX_OBJECTS)throw new IllegalArgumentException("Select at most "+MAX_OBJECTS+" objects");
        sort(found);
        return new ObjectGroup(found,offset==null?ZERO:offset);
    }

    /** Adds the object if absent, removes it if present; null when the result would be empty. */
    public ObjectGroup toggle(Document d,int li,int si){
        requireValid(d);
        List<int[]> next=new ArrayList<>();boolean removed=false;
        for(Ref r:refs){if(r.layer==li&&r.shape==si)removed=true;else next.add(new int[]{r.layer,r.shape});}
        if(!removed)next.add(new int[]{li,si});
        return next.isEmpty()?null:of(d,next,offset);
    }

    public int size(){return refs.size();}
    public List<Ref> refs(){return refs;}
    public boolean member(int li,int si){for(Ref r:refs)if(r.layer==li&&r.shape==si)return true;return false;}

    public boolean valid(Document d){
        if(d==null)return false;
        for(Ref r:refs){
            if(r.layer<0||r.layer>=d.layers.size())return false;
            Layer l=d.layers.get(r.layer);
            if(r.shape<0||r.shape>=l.shapes.size()||l.shapes.get(r.shape)!=r.identity||ToolSettings.blocked(l,true)!=null)return false;
        }
        return true;
    }
    private void requireValid(Document d){if(!valid(d))throw new IllegalStateException("Selection expired");}

    /** Canonical bounds of all members. */
    public Bounds bounds(Document d){
        requireValid(d);Bounds b=new Bounds();
        for(Ref r:refs){Bounds s=r.identity.bounds();b.add(new V(s.minX,s.minY));b.add(new V(s.maxX,s.maxY));}
        return b;
    }
    /** World point inside the group's frame, grown by radius: a touch-sized move target. */
    public boolean contains(Document d,V p,double radius){
        if(!valid(d))return false;Bounds b=bounds(d);double x=p.x-offset.x,y=p.y-offset.y;
        return x>=b.minX-radius&&x<=b.maxX+radius&&y>=b.minY-radius&&y<=b.maxY+radius;
    }

    /** One similarity transform of every member about a canonical pivot. */
    public Result transform(Document d,V pivot,double degrees,double factor,V shift){
        requireValid(d);Document next=d;
        for(Ref r:refs)next=ObjectEditing.transform(next,r.layer,r.shape,pivot,degrees,factor,shift,false);
        return new Result(next,follow(next,refs));
    }
    public Result move(Document d,V shift){return transform(d,ZERO,0,1,shift);}
    /**
     * One construction transform (mirror, two-point alignment, repeat last) on every member, in one revision. With copy the
     * transformed copies are appended above each layer's artwork and become the group. The transform becomes the document's last.
     */
    public Result apply(Document d,Construction.Transform t,boolean copy){
        requireValid(d);Document next=d;List<Ref> out=new ArrayList<>();
        for(Ref r:refs){
            next=ObjectEditing.apply(next,r.layer,r.shape,t,copy);
            int index=copy?next.layers.get(r.layer).shapes.size()-1:r.shape;
            out.add(new Ref(r.layer,index,next.layers.get(r.layer).shapes.get(index)));
        }
        return new Result(next,new ObjectGroup(out,offset));
    }
    public Result mirror(Document d,V a,V b,boolean copy){return apply(d,Construction.mirror(a,b),copy);}
    public Result alignPoints(Document d,V a,V b,V c,V e,boolean resize,boolean copy){return apply(d,Construction.align(a,b,c,e,resize),copy);}
    /** Members as {layer, shape} pairs, e.g. for ArrayBuilder. */
    public List<int[]> members(){
        List<int[]> m=new ArrayList<>();for(Ref r:refs)m.add(new int[]{r.layer,r.shape});return m;
    }

    /** Copies are appended above each layer's artwork in their original relative order and become the selection. */
    public Result duplicate(Document d,V shift){
        requireValid(d);Document next=d;List<Ref> copies=new ArrayList<>();
        for(Ref r:refs){
            next=ObjectEditing.transform(next,r.layer,r.shape,ZERO,0,1,shift,true);
            int last=next.layers.get(r.layer).shapes.size()-1;
            copies.add(new Ref(r.layer,last,next.layers.get(r.layer).shapes.get(last)));
        }
        return new Result(next,new ObjectGroup(copies,offset));
    }

    /** Removes every member; higher paint indices first so the others keep their positions. */
    public Document delete(Document d){
        requireValid(d);List<Ref> order=new ArrayList<>(refs);
        order.sort(Comparator.comparingInt((Ref r)->r.layer).thenComparing(r->-r.shape));
        Document next=d;for(Ref r:order)next=ObjectEditing.delete(next,r.layer,r.shape);
        return next;
    }

    /** Align to the group's own bounds, or space centres evenly between the outermost two. */
    public Result align(Document d,Align mode){
        requireValid(d);
        if(refs.size()<2)throw new IllegalArgumentException("Select two or more objects to align");
        boolean distribute=mode==Align.DISTRIBUTE_X||mode==Align.DISTRIBUTE_Y;
        if(distribute&&refs.size()<3)throw new IllegalArgumentException("Select three or more objects to distribute");
        Bounds g=bounds(d);double[] shifts=new double[refs.size()];
        if(distribute){
            boolean x=mode==Align.DISTRIBUTE_X;Integer[] order=new Integer[refs.size()];
            for(int i=0;i<order.length;i++)order[i]=i;
            java.util.Arrays.sort(order,Comparator.comparingDouble(i->center(refs.get(i).identity.bounds(),x)));
            double first=center(refs.get(order[0]).identity.bounds(),x),last=center(refs.get(order[order.length-1]).identity.bounds(),x),step=(last-first)/(order.length-1);
            for(int k=1;k<order.length-1;k++)shifts[order[k]]=first+k*step-center(refs.get(order[k]).identity.bounds(),x);
        }else for(int i=0;i<refs.size();i++){
            Bounds b=refs.get(i).identity.bounds();
            switch(mode){
                case LEFT:shifts[i]=g.minX-b.minX;break;
                case RIGHT:shifts[i]=g.maxX-b.maxX;break;
                case CENTER:shifts[i]=(g.minX+g.maxX)/2-(b.minX+b.maxX)/2;break;
                case TOP:shifts[i]=g.minY-b.minY;break;
                case BOTTOM:shifts[i]=g.maxY-b.maxY;break;
                default:shifts[i]=(g.minY+g.maxY)/2-(b.minY+b.maxY)/2;
            }
        }
        boolean horizontal=mode==Align.LEFT||mode==Align.CENTER||mode==Align.RIGHT||mode==Align.DISTRIBUTE_X;
        Document next=d;
        for(int i=0;i<refs.size();i++){
            Ref r=refs.get(i);V shift=horizontal?new V(shifts[i],0):new V(0,shifts[i]);
            next=ObjectEditing.transform(next,r.layer,r.shape,ZERO,0,1,shift,false);
        }
        return new Result(next,follow(next,refs));
    }

    /** Corner/rotation handles of the group frame, same layout as a single object. */
    public Drag beginHandle(Document d,V start,double minHalf,double gap,double radius){
        if(!valid(d))return null;
        ObjectHandles.Frame f=new ObjectHandles.Frame(bounds(d),offset,minHalf,gap);int h=f.hit(start,radius);
        return h<0?null:new Drag(d,this,f,h,start);
    }
    public Move beginMove(Document d,V start,double radius){return contains(d,start,radius)?new Move(d,this,start):null;}

    public static final class Drag {
        private final Document base;private final ObjectGroup group;private final int handle;private final V start;public final ObjectHandles.Frame frame;
        private Drag(Document base,ObjectGroup group,ObjectHandles.Frame frame,int handle,V start){this.base=base;this.group=group;this.frame=frame;this.handle=handle;this.start=start;}
        public ObjectHandles.Preview preview(V current){return ObjectHandles.preview(frame,handle,start,current);}
        public Result finish(Document current,V end){
            if(current!=base)throw new IllegalStateException("Drawing changed during group transform");
            ObjectHandles.Preview p=preview(end);return group.transform(base,p.pivot.sub(group.offset),p.degrees,p.factor,ZERO);
        }
    }
    public static final class Move {
        private final Document base;private final ObjectGroup group;private final V start;
        private Move(Document base,ObjectGroup group,V start){this.base=base;this.group=group;this.start=start;}
        public V delta(V current){return current.sub(start);}
        public Result finish(Document current,V end){
            if(current!=base)throw new IllegalStateException("Drawing changed during group move");
            return group.move(base,delta(end));
        }
    }

    private ObjectGroup follow(Document next,List<Ref> from){
        List<Ref> moved=new ArrayList<>();
        for(Ref r:from)moved.add(new Ref(r.layer,r.shape,next.layers.get(r.layer).shapes.get(r.shape)));
        return new ObjectGroup(moved,offset);
    }
    private static void sort(List<Ref> refs){refs.sort(Comparator.comparingInt((Ref r)->r.layer).thenComparingInt(r->r.shape));}
    private static double center(Bounds b,boolean x){return x?(b.minX+b.maxX)/2:(b.minY+b.maxY)/2;}

    /** Outline enters the rectangle: sampled curve polyline against the box, plus full containment. */
    static boolean touches(Shape s,double minX,double minY,double maxX,double maxY){
        Bounds b=s.bounds();
        if(b.maxX<minX||b.minX>maxX||b.maxY<minY||b.minY>maxY)return false;
        if(b.minX>=minX&&b.maxX<=maxX&&b.minY>=minY&&b.maxY<=maxY)return true;
        for(Contour t:s.contours)for(Cubic c:t.curves){
            V prev=c.a;
            for(int k=1;k<=SAMPLES;k++){
                V p=k==SAMPLES?c.d:c.at(k/(double)SAMPLES);
                if(segmentHitsBox(prev,p,minX,minY,maxX,maxY))return true;
                prev=p;
            }
        }
        return false;
    }
    /** Liang–Barsky clip: true when any part of segment p–q lies inside the closed box. */
    static boolean segmentHitsBox(V p,V q,double minX,double minY,double maxX,double maxY){
        double t0=0,t1=1,dx=q.x-p.x,dy=q.y-p.y;
        double[] pp={-dx,dx,-dy,dy},qq={p.x-minX,maxX-p.x,p.y-minY,maxY-p.y};
        for(int i=0;i<4;i++){
            if(pp[i]==0){if(qq[i]<0)return false;continue;}
            double r=qq[i]/pp[i];
            if(pp[i]<0){if(r>t1)return false;if(r>t0)t0=r;}
            else{if(r<t0)return false;if(r<t1)t1=r;}
        }
        return t0<=t1;
    }
}
