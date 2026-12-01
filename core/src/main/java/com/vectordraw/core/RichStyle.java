package com.vectordraw.core;

import java.util.*;
import java.util.function.Function;
import static com.vectordraw.core.Geometry.*;
import static com.vectordraw.core.Document.*;

/** Immutable rich appearance. Stored outlines remain the authoritative rendered geometry. */
public final class RichStyle {
    private RichStyle(){}
    public static V map(V p,Function<Cubic,Cubic> f){return f.apply(Cubic.line(p,p)).a;}
    public static final class Gradient {
        public final boolean radial;
        public final V start,end;
        private final int[] colors;
        private final double[] stops;
        public Gradient(boolean radial,V start,V end,int[] colors,double[] stops){
            if(start.distance(end)<1e-6||colors.length<2||colors.length>16||colors.length!=stops.length||stops[0]!=0||stops[stops.length-1]!=1)throw new IllegalArgumentException("Invalid gradient");
            for(int i=0;i<stops.length;i++)if(!Double.isFinite(stops[i])||i>0&&((float)stops[i]<=(float)stops[i-1]))throw new IllegalArgumentException("Gradient stops must increase");
            this.radial=radial;this.start=start;this.end=end;this.colors=colors.clone();this.stops=stops.clone();
        }
        public int[] colors(){return colors.clone();} public double[] stops(){return stops.clone();}
        public Gradient map(Function<Cubic,Cubic> f){return new Gradient(radial,RichStyle.map(start,f),RichStyle.map(end,f),colors,stops);}
    }
    public enum Font { SANS, SERIF, MONO }
    /** Frame maps local millimetres to document coordinates. Baseline, if supplied, is a frozen local path. */
    public static final class Text {
        public final String value;public final Font font;public final double size,offset;
        public final V origin,xAxis,yAxis;public final List<Cubic> baseline;
        public Text(String value,Font font,double size,double offset,V origin,V xAxis,V yAxis,List<Cubic> baseline){
            if(value==null||value.trim().isEmpty()||value.length()>256||!value.matches("[ -~]+")||font==null||!Double.isFinite(size)||size<.1||size>200||!Double.isFinite(offset)||offset<0||offset>5000||baseline.size()>512)throw new IllegalArgumentException("Text requires 1–256 printable ASCII characters, size 0.1–200 mm");
            V x=xAxis.sub(origin),y=yAxis.sub(origin);double a=Math.hypot(x.x,x.y),b=Math.hypot(y.x,y.y);if(a<1e-6||b<1e-6||Math.abs(x.x*y.x+x.y*y.y)>a*b*1e-7||Math.abs(a-b)>Math.max(a,b)*1e-7)throw new IllegalArgumentException("Text frame must be a similarity transform");
            if(!baseline.isEmpty())new Contour(baseline,false);
            this.value=value;this.font=font;this.size=size;this.offset=offset;this.origin=origin;this.xAxis=xAxis;this.yAxis=yAxis;this.baseline=Collections.unmodifiableList(new ArrayList<>(baseline));
        }
        public V world(V p){return origin.add(xAxis.sub(origin).mul(p.x)).add(yAxis.sub(origin).mul(p.y));}
        public Text map(Function<Cubic,Cubic> f){return new Text(value,font,size,offset,RichStyle.map(origin,f),RichStyle.map(xAxis,f),RichStyle.map(yAxis,f),baseline);}
        public Text edit(String value,Font font,double size,double offset){return new Text(value,font,size,offset,origin,xAxis,yAxis,baseline);}
    }
    /** Chord lower bound and control-polygon upper bound share a global subdivision budget. */
    public static final class Arc {
        private final List<Cubic> pieces=new ArrayList<>();private final double[] lengths;private double upper;
        public Arc(List<Cubic> curves){if(curves.isEmpty()||curves.size()>512)throw new IllegalArgumentException("Choose an open baseline of at most 512 curves");new Contour(curves,false);for(Cubic c:curves)flatten(c,0,.0005/curves.size());lengths=new double[pieces.size()+1];for(int i=0;i<pieces.size();i++)lengths[i+1]=lengths[i]+pieces.get(i).a.distance(pieces.get(i).d);if(length()<1e-6)throw new IllegalArgumentException("Zero length baseline");}
        private void flatten(Cubic c,int depth,double budget){double chord=c.a.distance(c.d),poly=c.a.distance(c.b)+c.b.distance(c.c)+c.c.distance(c.d);if(poly-chord<=budget&&Math.max(segmentDistance(c.b,c.a,c.d),segmentDistance(c.c,c.a,c.d))<=.005){if(pieces.size()>=32768)throw new IllegalArgumentException("Text baseline too complex");upper+=poly;if(chord>0)pieces.add(c);return;}if(depth>=20)throw new IllegalArgumentException("Text baseline cannot meet tolerance");for(Cubic part:PathEditing.split(c,.5))flatten(part,depth+1,budget/2);}
        public double length(){return lengths[lengths.length-1];}
        public double upperLength(){return Math.max(length(),upper);}
        public V[] frame(double s){
            if(!Double.isFinite(s)||s<0||s>length())throw new IllegalArgumentException("Text does not fit baseline");int i=Arrays.binarySearch(lengths,s);if(i<0)i=-i-1;i=Math.max(1,Math.min(i,lengths.length-1));Cubic c=pieces.get(i-1);double target=s-lengths[i-1],lo=0,hi=1;
            // Invert the partial chord on the accepted subcurve. Its difference from partial
            // arc length is bounded by that subcurve's polygon-minus-chord budget.
            double t=target<=0?0:target>=lengths[i]-lengths[i-1]?1:.5;
            if(t==.5){for(int k=0;k<52;k++){t=(lo+hi)/2;double v=c.a.distance(c.at(t));if(v<target)lo=t;else hi=t;}t=(lo+hi)/2;}
            double u=1-t,dx=u*u*(c.b.x-c.a.x)+2*u*t*(c.c.x-c.b.x)+t*t*(c.d.x-c.c.x),dy=u*u*(c.b.y-c.a.y)+2*u*t*(c.c.y-c.b.y)+t*t*(c.d.y-c.c.y),n=Math.hypot(dx,dy);
            if(n==0){dx=c.d.x-c.a.x;dy=c.d.y-c.a.y;n=Math.hypot(dx,dy);}return new V[]{c.at(t),new V(dx/n,dy/n)};
        }
    }
    public static void plain(Shape s){if(s.gradient!=null||s.text!=null)throw new IllegalArgumentException("Convert rich object to plain vector first");}
}
