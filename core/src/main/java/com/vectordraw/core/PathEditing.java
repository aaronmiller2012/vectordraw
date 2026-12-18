package com.vectordraw.core;

import java.util.*;
import static com.vectordraw.core.Geometry.*;
import static com.vectordraw.core.Document.*;

/** Atomic vector edits; scissors and boundary assembly operate on single contours. */
public final class PathEditing {
    private PathEditing() {}
    public enum Operation { UNITE, SUBTRACT, INTERSECT, EXCLUDE, DIVIDE }
    public static Layer editable(Document d,int layer) {
        // Repeat documents store source-tile geometry; index-based edits apply to it directly (see RepeatEdits for touch input).
        Layer l=d.layers.get(layer);
        if(!l.visible||l.locked)throw new IllegalStateException("Select a visible, unlocked layer");
        return l;
    }
    public static Cubic[] split(Cubic c,double t){
        if(!Double.isFinite(t)||t<0||t>1)throw new IllegalArgumentException("Invalid curve parameter");
        V ab=c.a.lerp(c.b,t),bc=c.b.lerp(c.c,t),cd=c.c.lerp(c.d,t),abc=ab.lerp(bc,t),bcd=bc.lerp(cd,t),m=abc.lerp(bcd,t);
        return new Cubic[]{new Cubic(c.a,ab,abc,m),new Cubic(m,bcd,cd,c.d)};
    }
    /** Explicit closing segment, if needed. */
    public static List<Cubic> contour(Shape s){if(s.compound())throw new IllegalArgumentException("Choose a single contour for scissors");List<Cubic> q=new ArrayList<>(s.curves);V a=q.get(0).a,b=q.get(q.size()-1).d;if(s.closed&&a.distance(b)>0)q.add(Cubic.line(b,a));return q;}
    /** Split an open stroke or open a closed unfilled outline at a precise parameter. */
    public static List<Shape> cut(Shape s,double u){RichStyle.plain(s);
        if(s.compound()||s.closed&&(s.fill>>>24)!=0)throw new IllegalArgumentException("Scissors opens outlines, not filled objects; use Pathfinder");
        if((s.stroke>>>24)==0)throw new IllegalArgumentException("Select a visible stroke");
        List<Cubic> cs=contour(s);int n=cs.size();
        if(!Double.isFinite(u)||u<0||u>n)throw new IllegalArgumentException("Invalid cut location");
        if(s.closed&&u==n)u=0;
        if(!s.closed&&(u<=1e-9||u>=n-1e-9))throw new IllegalArgumentException("Cut inside the stroke, not at its endpoint");
        if(Math.abs(u-Math.rint(u))<1e-9)u=Math.rint(u);if(s.closed&&u==n)u=0;
        int i=(int)Math.floor(u);double t=u-i;
        List<Cubic> left=new ArrayList<>(cs.subList(0,i)),right=new ArrayList<>();
        if(t==0)right.addAll(cs.subList(i,n));else{Cubic[] pair=split(cs.get(i),t);left.add(pair[0]);right.add(pair[1]);right.addAll(cs.subList(i+1,n));}
        if(s.closed){right.addAll(left);return Collections.singletonList(new Shape(right,false,s.stroke,0,s.width));}
        return Arrays.asList(new Shape(left,false,s.stroke,0,s.width),new Shape(right,false,s.stroke,0,s.width));
    }
    public static Document cut(Document d,int layer,int index,double u){Layer l=editable(d,layer);List<Shape> q=new ArrayList<>(l.shapes);List<Shape> parts=cut(q.remove(index),u);q.addAll(index,parts);return d.layer(layer,l.shapes(q));}
    /** Replace adjacent operands atomically, preserving the order of untouched artwork. */
    public static Document replacePair(Document d,int layer,int a,int b,List<Shape> results){
        Layer l=editable(d,layer);checkPair(l,a,b);for(Shape s:results)if(!s.closed)throw new IllegalArgumentException("Boolean output must be closed");
        List<Shape> q=new ArrayList<>(l.shapes);int low=Math.min(a,b),high=Math.max(a,b);q.remove(high);q.remove(low);q.addAll(low,results);return d.layer(layer,l.shapes(q));
    }
    public static void checkPair(Layer l,int a,int b){
        if(a<0||b<0||a>=l.shapes.size()||b>=l.shapes.size()||Math.abs(a-b)!=1)throw new IllegalArgumentException("Choose two adjacent path numbers on the active layer");
        RichStyle.plain(l.shapes.get(a));RichStyle.plain(l.shapes.get(b));if(!l.shapes.get(a).closed||!l.shapes.get(b).closed)throw new IllegalArgumentException("Pathfinder requires two closed contours");
        if(l.shapes.get(a).segmentCount+l.shapes.get(b).segmentCount>2000)throw new IllegalArgumentException("Pathfinder input exceeds 2,000 curves");
    }
    /** Conservative guard against holes/nested contours: accept only outputs with separated control hull bounds. */
    public static List<Shape> separateContours(List<Shape> parts){
        if(parts.size()>128)throw new IllegalArgumentException("Too many result contours");
        for(int i=0;i<parts.size();i++){Shape a=parts.get(i);if(!a.closed)throw new IllegalArgumentException("Unclosed result");Bounds x=a.bounds();for(int j=0;j<i;j++){Bounds y=parts.get(j).bounds();if(x.minX<=y.maxX&&y.minX<=x.maxX&&x.minY<=y.maxY&&y.minY<=x.maxY)throw new IllegalArgumentException("Result may contain holes or interacting contours; original artwork retained");}}
        return parts;
    }
    private static List<Cubic> oriented(Shape s,boolean reverse){List<Cubic> q=new ArrayList<>(s.curves);if(reverse){Collections.reverse(q);for(int i=0;i<q.size();i++)q.set(i,q.get(i).reverse());}return q;}
    /** Assemble explicitly ordered open paths into a separate filled contour. Original outlines are untouched. */
    public static Document fillBoundary(Document d,int layer,List<Integer> order,double tolerance,int color){
        Layer l=editable(d,layer);if(order.size()<2||order.size()>128||new HashSet<>(order).size()!=order.size()||!Double.isFinite(tolerance)||tolerance<0||tolerance>.1||(color>>>24)==0)throw new IllegalArgumentException("Choose distinct open paths, visible color and tolerance 0–0.1 mm");
        List<Shape> src=new ArrayList<>();int count=0;for(int i:order){if(i<0||i>=l.shapes.size())throw new IllegalArgumentException("Invalid path number");Shape s=l.shapes.get(i);if(s.closed)throw new IllegalArgumentException("Choose open boundary paths");count+=s.curves.size();if(count>4000)throw new IllegalArgumentException("Boundary exceeds 4,000 curves");src.add(s);}
        List<Cubic> best=null;double bestGap=Double.POSITIVE_INFINITY;
        // Dynamic programming over the two orientations, minimizing the sum of gaps in the supplied cyclic order.
        int n=src.size();for(int initial=0;initial<2;initial++){
            double[][] cost=new double[n][2];int[][] prev=new int[n][2];for(double[] row:cost)Arrays.fill(row,Double.POSITIVE_INFINITY);cost[0][initial]=0;
            for(int i=1;i<n;i++)for(int a=0;a<2;a++)for(int b=0;b<2;b++){
                double gap=end(src.get(i-1),a).distance(start(src.get(i),b));double v=cost[i-1][a]+gap;if(gap<=tolerance&&v<cost[i][b]){cost[i][b]=v;prev[i][b]=a;}}
            for(int last=0;last<2;last++){double gap=end(src.get(n-1),last).distance(start(src.get(0),initial)),v=cost[n-1][last]+gap;if(gap>tolerance||v>=bestGap)continue;
                int[] dirs=new int[n];dirs[n-1]=last;for(int i=n-1;i>0;i--)dirs[i-1]=prev[i][dirs[i]];
                List<Cubic> q=new ArrayList<>();for(int i=0;i<n;i++){List<Cubic> p=oriented(src.get(i),dirs[i]==1);if(!q.isEmpty()){V a=q.get(q.size()-1).d,b=p.get(0).a;if(a.distance(b)>0)q.add(Cubic.line(a,b));}q.addAll(p);}V a=q.get(q.size()-1).d,b=q.get(0).a;if(a.distance(b)>0)q.add(Cubic.line(a,b));best=q;bestGap=v;}
        }
        if(best==null)throw new IllegalArgumentException("Paths do not form an endpoint-connected loop in this order");
        // Put fill below the first selected boundary to avoid covering its stroke.
        List<Shape> q=new ArrayList<>(l.shapes);q.add(Collections.min(order),new Shape(best,true,0,color,src.get(0).width));return d.layer(layer,l.shapes(q));
    }
    private static V start(Shape s,int r){return r==0?s.curves.get(0).a:s.curves.get(s.curves.size()-1).d;}
    private static V end(Shape s,int r){return start(s,1-r);}
}
