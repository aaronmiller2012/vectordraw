package com.vectordraw.core;

import java.util.*;
import static com.vectordraw.core.Document.*;
import static com.vectordraw.core.Geometry.*;

/** Lossless contour operations. These commands never perform a Boolean union. */
public final class ContourEditing {
    private ContourEditing() {}
    public static final class Pick {
        public final int layer,shape,contour,segment,point;
        public final V offset;
        public final double distance;
        private Pick(int l,int s,int c,int g,int p,V o,double d){layer=l;shape=s;contour=c;segment=g;point=p;offset=o;distance=d;}
        public boolean valid(Document d){if(layer<0||layer>=d.layers.size())return false;Layer l=d.layers.get(layer);if(!l.visible||l.locked||l.opacity==0||shape<0||shape>=l.shapes.size())return false;Shape s=l.shapes.get(shape);return contour>=0&&contour<s.contours.size();}
    }
    private static boolean near(Bounds b,V p,double r){return p.x>=b.minX-r&&p.x<=b.maxX+r&&p.y>=b.minY-r&&p.y<=b.maxY+r;}
    private static boolean near(Cubic c,V p,double r){double x=Math.min(Math.min(c.a.x,c.b.x),Math.min(c.c.x,c.d.x)),y=Math.min(Math.min(c.a.y,c.b.y),Math.min(c.c.y,c.d.y));double X=Math.max(Math.max(c.a.x,c.b.x),Math.max(c.c.x,c.d.x)),Y=Math.max(Math.max(c.a.y,c.b.y),Math.max(c.c.y,c.d.y));return p.x>=x-r&&p.x<=X+r&&p.y>=y-r&&p.y<=Y+r;}
    // Subdivide until the control polygon is within a small fraction of the pick radius.
    private static double distance(Cubic c,V p,double r,int depth,int[] work){
        if(++work[0]>250000)throw new IllegalArgumentException("Selection too complex; zoom in");
        if(!near(c,p,r))return Double.POSITIVE_INFINITY;
        double flat=Math.max(segmentDistance(c.b,c.a,c.d),segmentDistance(c.c,c.a,c.d));
        if(depth>=18||flat<=r*.02)return segmentDistance(p,c.a,c.d);
        V ab=c.a.lerp(c.b,.5),bc=c.b.lerp(c.c,.5),cd=c.c.lerp(c.d,.5),abc=ab.lerp(bc,.5),bcd=bc.lerp(cd,.5),m=abc.lerp(bcd,.5);
        return Math.min(distance(new Cubic(c.a,ab,abc,m),p,r,depth+1,work),distance(new Cubic(m,bcd,cd,c.d),p,r,depth+1,work));
    }
    public static Pick pick(Document d,V p,double radius,Pick selected){
        if(!Double.isFinite(radius)||radius<=0)throw new IllegalArgumentException("Invalid selection radius");
        Pick best=null,edge=null;
        // Only exposed control handles on the selected contour participate in handle picking.
        if(selected!=null&&selected.valid(d)){
            Contour t=d.layers.get(selected.layer).shapes.get(selected.shape).contours.get(selected.contour);V q=p.sub(selected.offset);
            for(int i=0;i<t.curves.size();i++){Cubic c=t.curves.get(i);V[] pts={c.a,c.b,c.c,c.d};for(int j=0;j<4;j++){double a=q.distance(pts[j]);if(a<=radius&&(best==null||a<best.distance))best=new Pick(selected.layer,selected.shape,selected.contour,i,j,selected.offset,a);}}
            if(best!=null)return best;
        }
        int[] work={0};
        for(int li=d.layers.size()-1;li>=0;li--){Layer l=d.layers.get(li);if(!l.visible||l.locked||l.opacity==0||l.clip!=null&&!ManualEdit.contains(l.clip,p))continue;
            for(int si=l.shapes.size()-1;si>=0;si--){Shape s=l.shapes.get(si);Bounds b=s.bounds();for(V o:d.offsets(b,Math.max(radius,s.width/2))){V q=p.sub(o);if(!near(b,q,radius))continue;
                for(int ci=0;ci<s.contours.size();ci++){Contour t=s.contours.get(ci);for(int gi=0;gi<t.curves.size();gi++){Cubic c=t.curves.get(gi);if(!near(c,q,radius))continue;double a=q.distance(c.a),z=q.distance(c.d);if(a<=radius&&(best==null||a<best.distance))best=new Pick(li,si,ci,gi,0,o,a);if(z<=radius&&(best==null||z<best.distance))best=new Pick(li,si,ci,gi,3,o,z);
                        if(best==null){double e=distance(c,q,radius,0,work);if(e<=radius&&(edge==null||e<edge.distance))edge=new Pick(li,si,ci,-1,-1,o,e);}}
                    if(best==null&&t.closed){double e=segmentDistance(q,t.curves.get(t.curves.size()-1).d,t.curves.get(0).a);if(e<=radius&&(edge==null||e<edge.distance))edge=new Pick(li,si,ci,-1,-1,o,e);}
                }
            }}
        }
        return best!=null?best:edge;
    }
    /** Whole-object hit testing follows paint order, not nearest anchor. */
    public static Pick pickObject(Document d,V p,double radius){
        if(!Double.isFinite(radius)||radius<=0)throw new IllegalArgumentException("Invalid selection radius");
        if(p.x<d.x()||p.y<d.y()||p.x>d.x()+d.width()||p.y>d.y()+d.height())return null;
        int[] work={0};
        for(int li=d.layers.size()-1;li>=0;li--){
            Layer l=d.layers.get(li);
            if(ToolSettings.blocked(l,false)!=null||l.clip!=null&&!ManualEdit.contains(l.clip,p))continue;
            for(int si=l.shapes.size()-1;si>=0;si--){
                Shape s=l.shapes.get(si);boolean filled=s.closed&&(s.gradient!=null||(s.fill>>>24)!=0),stroked=(s.stroke>>>24)!=0;
                if(!filled&&!stroked)continue;
                double r=radius+(stroked?s.width/2:0);Bounds b=s.bounds();
                List<V> offsets=d.offsets(b,r);
                for(int oi=offsets.size()-1;oi>=0;oi--){V o=offsets.get(oi),q=p.sub(o);if(!near(b,q,r))continue;
                    if(filled&&ManualEdit.contains(s,q))return selection(li,si,0,o);
                    if(stroked)for(Cubic edge:s.edges())if(distance(edge,q,r,0,work)<=r)return selection(li,si,0,o);
                }
            }
        }
        return null;
    }
    public static Pick selection(int l,int s,int c,V o){return new Pick(l,s,c,-1,-1,o,0);}
    private static Layer editable(Document d,int layer){Layer l=d.layers.get(layer);if(!l.visible||l.locked)throw new IllegalStateException("Select a visible, unlocked layer");return l;}
    public static Document make(Document d,int layer,List<Integer> ids,FillRule rule){
        Layer l=editable(d,layer);TreeSet<Integer> ordered=new TreeSet<>(ids);if(ids.size()<2||ordered.size()!=ids.size()||ordered.first()<0||ordered.last()>=l.shapes.size()||ordered.last()-ordered.first()+1!=ids.size())throw new IllegalArgumentException("Choose adjacent, distinct path numbers");
        Shape base=l.shapes.get(ordered.first());List<Contour> contours=new ArrayList<>();
        for(int i:ordered){Shape s=l.shapes.get(i);RichStyle.plain(s);if(!s.closed||s.stroke!=base.stroke||s.fill!=base.fill||s.width!=base.width)throw new IllegalArgumentException("Choose closed paths with identical stroke, fill and width");if(s.compound()&&s.fillRule!=rule)throw new IllegalArgumentException("Existing compound paths must use the chosen fill rule");contours.addAll(s.contours);if(contours.size()>128)throw new IllegalArgumentException("Compound contour limit is 128");}
        Shape result=new Shape(contours,rule,base.stroke,base.fill,base.width);List<Shape> q=new ArrayList<>(l.shapes);q.subList(ordered.first(),ordered.last()+1).clear();q.add(ordered.first(),result);return d.layer(layer,l.shapes(q));
    }
    /** Releasing as outlines cannot paint holes; releasing as filled objects is an explicit appearance change. */
    public static Document release(Document d,int layer,int index,boolean outlines,int fallbackStroke){
        Layer l=editable(d,layer);Shape s=l.shapes.get(index);RichStyle.plain(s);if(!s.compound())throw new IllegalArgumentException("Select a compound path");int stroke=s.stroke;if(outlines&&(stroke>>>24)==0)stroke=fallbackStroke;if(outlines&&(stroke>>>24)==0)throw new IllegalArgumentException("Choose a visible stroke color");
        List<Shape> parts=new ArrayList<>();for(Contour c:s.contours)parts.add(new Shape(Collections.singletonList(c),s.fillRule,stroke,outlines?0:s.fill,s.width));List<Shape> q=new ArrayList<>(l.shapes);q.remove(index);q.addAll(index,parts);return d.layer(layer,l.shapes(q));
    }
    public static Document rule(Document d,int layer,int index,FillRule rule){Shape s=editable(d,layer).shapes.get(index);RichStyle.plain(s);return s.fillRule==rule?d:d.shape(layer,index,new Shape(s.contours,rule,s.stroke,s.fill,s.width));}
    public static Document reverse(Document d,int layer,int index,int contour){Shape s=editable(d,layer).shapes.get(index);RichStyle.plain(s);List<Contour> all=new ArrayList<>(s.contours);Contour t=all.get(contour);List<Cubic> curves=new ArrayList<>();for(int i=t.curves.size()-1;i>=0;i--)curves.add(t.curves.get(i).reverse());all.set(contour,new Contour(curves,t.closed));return d.shape(layer,index,new Shape(all,s.fillRule,s.stroke,s.fill,s.width));}
    public static Shape outline(Shape s,int contour,int color){if((color>>>24)==0)throw new IllegalArgumentException("Choose a visible stroke color");return new Shape(Collections.singletonList(s.contours.get(contour)),s.fillRule,color,0,s.width);}
    /** Cut one contour of an outline-only compound; all other contours stay in place. */
    public static Document cut(Document d,int layer,int index,int contour,double u){Layer l=PathEditing.editable(d,layer);Shape s=l.shapes.get(index);RichStyle.plain(s);if(contour<0||contour>=s.contours.size())throw new IllegalArgumentException("Invalid contour number");if(!s.compound())return PathEditing.cut(d,layer,index,u);if((s.fill>>>24)!=0)throw new IllegalArgumentException("Filled compound paths require a filled-shape knife");List<Contour> rest=new ArrayList<>(s.contours);Contour t=rest.remove(contour);Shape piece=new Shape(Collections.singletonList(t),s.fillRule,s.stroke,0,s.width);List<Shape> parts=PathEditing.cut(piece,u);List<Shape> q=new ArrayList<>(l.shapes);q.set(index,new Shape(rest,s.fillRule,s.stroke,s.fill,s.width));q.addAll(index+1,parts);return d.layer(layer,l.shapes(q));}
}
