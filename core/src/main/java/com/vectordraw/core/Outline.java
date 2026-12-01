package com.vectordraw.core;

import java.util.*;
import static com.vectordraw.core.Geometry.*;
import static com.vectordraw.core.Document.*;

/** Session-only outline geometry, with exact cubic subpaths for manual guided tracing. */
public final class Outline {
    public enum Kind { LINE, RECTANGLE, SQUARE, ELLIPSE, CIRCLE, TRIANGLE, HEXAGON, POLYGON, STAR, ARC, FRENCH_CURVE, DIAMOND, RIGHT_TRIANGLE, OCTAGON, PARALLELOGRAM, ROUNDED_RECTANGLE, QUARTER_ARC, S_CURVE, LENS, FRENCH_CURVE_2, PENTAGON, HEPTAGON, DECAGON, DODECAGON, EQUILATERAL_TRIANGLE, SEMICIRCLE, OGEE, TEARDROP }
    public final Kind kind; public final V center; public final double w,h,angle; public final int sides;
    public final List<Cubic> curves; public final boolean closed; public final boolean custom;
    public Outline(Kind kind,V center,double w,double h,double angle,int sides){
        if(kind==null||!Double.isFinite(w)||!Double.isFinite(h)||w<.001||h<.001||w>10000||h>10000||!Double.isFinite(angle)||sides<3||sides>64)throw new IllegalArgumentException("Invalid guide dimensions or sides");
        if(kind==Kind.SQUARE||kind==Kind.CIRCLE)h=w;else if(kind==Kind.EQUILATERAL_TRIANGLE){h=w*Math.sqrt(3)/2;if(h<.001)throw new IllegalArgumentException("Equilateral height must be at least 0.001 mm");}
        this.custom=false;this.kind=kind;this.center=center;this.w=w;this.h=h;this.angle=angle%360;this.sides=sides;
        double x=w/2,y=(kind==Kind.SQUARE||kind==Kind.CIRCLE)?x:h/2;List<Cubic> cs=new ArrayList<>();List<V> ps=new ArrayList<>();
        closed=kind!=Kind.LINE&&kind!=Kind.ARC&&kind!=Kind.FRENCH_CURVE&&kind!=Kind.QUARTER_ARC&&kind!=Kind.S_CURVE&&kind!=Kind.FRENCH_CURVE_2&&kind!=Kind.OGEE;
        switch(kind){
            case FRENCH_CURVE: V f0=new V(-x,y*.75),f1=new V(0,-y*.4),f2=new V(x,-y*.7);cs.add(new Cubic(f0,new V(-x*.8,-y*.75),new V(-x*.35,-y*.8),f1));cs.add(new Cubic(f1,new V(x*.35,0),new V(x*.75,y*.1),f2));break;
            case DIAMOND:ps.addAll(Arrays.asList(new V(0,-y),new V(x,0),new V(0,y),new V(-x,0)));break;
            case RIGHT_TRIANGLE:ps.addAll(Arrays.asList(new V(-x,-y),new V(x,y),new V(-x,y)));break;
            case PARALLELOGRAM:ps.addAll(Arrays.asList(new V(-x*.5,-y),new V(x,-y),new V(x*.5,y),new V(-x,y)));break;
            case ROUNDED_RECTANGLE:rounded(cs,x,y);break;
            case S_CURVE:V s0=new V(-x,y),s1=new V(0,0),s2=new V(x,-y);cs.add(new Cubic(s0,new V(-x,-y*.1),new V(-x*.5,0),s1));cs.add(new Cubic(s1,new V(x*.5,0),new V(x,y*.1),s2));break;
            case LENS:V l0=new V(-x,0),l1=new V(x,0);cs.add(new Cubic(l0,new V(-x/3,-y*4/3),new V(x/3,-y*4/3),l1));cs.add(new Cubic(l1,new V(x/3,y*4/3),new V(-x/3,y*4/3),l0));break;
            case FRENCH_CURVE_2:V q0=new V(-x,y),q1=new V(-x*.25,-y*.65),q2=new V(x,-y);cs.add(new Cubic(q0,new V(-x*.95,-y*.1),new V(-x*.75,-y*.65),q1));cs.add(new Cubic(q1,new V(x*.25,-y*.65),new V(x*.65,-y*.3),q2));break;
            case OGEE: V o0=new V(-x,y),o1=new V(0,0),o2=new V(x,-y);cs.add(new Cubic(o0,new V(-x*.25,y),new V(-x*.45,0),o1));cs.add(new Cubic(o1,new V(x*.45,0),new V(x*.25,-y),o2));break;
            case TEARDROP: V t0=new V(0,-y),t1=new V(0,y);cs.add(new Cubic(t0,new V(x*.25,-y*.4),new V(x*1.5,y),t1));cs.add(new Cubic(t1,new V(-x*1.5,y),new V(-x*.25,-y*.4),t0));break;
            case EQUILATERAL_TRIANGLE:double ey=w*Math.sqrt(3)/4;ps.addAll(Arrays.asList(new V(0,-ey),new V(x,ey),new V(-x,ey)));break;
            case SEMICIRCLE:double sk=.5522847498307936;V sa=new V(x,0),sb=new V(0,-y),sc=new V(-x,0);cs.add(new Cubic(sa,new V(x,-sk*y),new V(sk*x,-y),sb));cs.add(new Cubic(sb,new V(-sk*x,-y),new V(-x,-sk*y),sc));cs.add(Cubic.line(sc,sa));break;
            case LINE:ps.add(new V(-x,0));ps.add(new V(x,0));break;
            case SQUARE:case RECTANGLE:ps.addAll(Arrays.asList(new V(-x,-y),new V(x,-y),new V(x,y),new V(-x,y)));break;
            case CIRCLE:case ELLIPSE:case ARC:case QUARTER_ARC:
                double k=.5522847498307936;V a=new V(x,0),b=new V(0,y),c=new V(-x,0),d=new V(0,-y);
                cs.add(new Cubic(a,new V(x,k*y),new V(k*x,y),b));if(kind==Kind.QUARTER_ARC)break;cs.add(new Cubic(b,new V(-k*x,y),new V(-x,k*y),c));
                if(kind!=Kind.ARC){cs.add(new Cubic(c,new V(-x,-k*y),new V(-k*x,-y),d));cs.add(new Cubic(d,new V(k*x,-y),new V(x,-k*y),a));}break;
            default:int n=kind==Kind.TRIANGLE?3:kind==Kind.HEXAGON?6:kind==Kind.OCTAGON?8:kind==Kind.PENTAGON?5:kind==Kind.HEPTAGON?7:kind==Kind.DECAGON?10:kind==Kind.DODECAGON?12:kind==Kind.STAR?sides*2:sides;
                for(int i=0;i<n;i++){double t=-Math.PI/2+2*Math.PI*i/n, r=kind==Kind.STAR&&i%2==1?.45:1;ps.add(new V(x*r*Math.cos(t),y*r*Math.sin(t)));}
        }
        if(!ps.isEmpty()){if(closed)ps.add(ps.get(0));for(int i=1;i<ps.size();i++)cs.add(Cubic.line(ps.get(i-1),ps.get(i)));}
        List<Cubic> out=new ArrayList<>();for(Cubic c:cs)out.add(transform(c,center,this.angle,new V(0,0)));curves=Collections.unmodifiableList(out);
    }
    private Outline(List<Cubic> curves,boolean closed,V center,double w,double h,double angle){this.custom=true;this.kind=Kind.LINE;this.center=center;this.w=w;this.h=h;this.angle=angle%360;this.sides=3;this.closed=closed;this.curves=Collections.unmodifiableList(new ArrayList<>(curves));}
    public static Outline custom(Shape shape){if(shape.compound())throw new IllegalArgumentException("Choose a single contour for a stencil");Bounds b=shape.bounds();List<Cubic> cs=new ArrayList<>(shape.curves);V end=cs.get(cs.size()-1).d,start=cs.get(0).a;if(shape.closed&&end.distance(start)>1e-8)cs.add(Cubic.line(end,start));return new Outline(cs,shape.closed,new V((b.minX+b.maxX)/2,(b.minY+b.maxY)/2),Math.max(.001,b.maxX-b.minX),Math.max(.001,b.maxY-b.minY),0);}
    public Outline resized(V center,double w,double h,double angle){if(!custom)return new Outline(kind,center,w,h,angle,sides);if(!Double.isFinite(w)||!Double.isFinite(h)||w<.001||h<.001||w>10000||h>10000||!Double.isFinite(angle))throw new IllegalArgumentException("Invalid guide dimensions");List<Cubic> out=new ArrayList<>();for(Cubic c:curves){V[] ps={c.a,c.b,c.c,c.d};for(int k=0;k<4;k++){V p=transform(ps[k],this.center,-this.angle,new V(0,0)).sub(this.center);ps[k]=transform(center.add(new V(p.x*w/this.w,p.y*h/this.h)),center,angle,new V(0,0));}out.add(new Cubic(ps[0],ps[1],ps[2],ps[3]));}return new Outline(out,closed,center,w,h,angle);}
    public String label(){return custom?"custom outline":kind.name().replace('_',' ').toLowerCase(Locale.ROOT);}
    private static void rounded(List<Cubic> cs,double x,double y){
        double r=Math.min(x,y)*.4,k=r*.5522847498307936;
        V a=new V(-x+r,-y),b=new V(x-r,-y),c=new V(x,-y+r),d=new V(x,y-r),e=new V(x-r,y),f=new V(-x+r,y),g=new V(-x,y-r),h=new V(-x,-y+r);
        cs.add(Cubic.line(a,b));cs.add(new Cubic(b,new V(b.x+k,b.y),new V(c.x,c.y-k),c));
        cs.add(Cubic.line(c,d));cs.add(new Cubic(d,new V(d.x,d.y+k),new V(e.x+k,e.y),e));
        cs.add(Cubic.line(e,f));cs.add(new Cubic(f,new V(f.x-k,f.y),new V(g.x,g.y+k),g));
        cs.add(Cubic.line(g,h));cs.add(new Cubic(h,new V(h.x,h.y-k),new V(a.x-k,a.y),a));
    }
    /** Map the initial two touch points onto the current points by a similarity transform. */
    public Outline gesture(V a,V b,V na,V nb){double d=a.distance(b),nd=na.distance(nb);if(d<1e-8||nd<1e-8)return this;double factor=Math.max(.001/Math.min(w,h),Math.min(10000/Math.max(w,h),nd/d));double rotation=Math.toDegrees(Math.atan2(nb.y-na.y,nb.x-na.x)-Math.atan2(b.y-a.y,b.x-a.x));V oldMid=a.lerp(b,.5),newMid=na.lerp(nb,.5);V mapped=transform(oldMid.add(center.sub(oldMid).mul(factor)),oldMid,rotation,newMid.sub(oldMid));return resized(mapped,w*factor,h*factor,angle+rotation);}
    public Shape filled(int color,double width){if(!closed)throw new IllegalStateException("Use a closed guide");return new Shape(curves,true,0,color,width);}
    public Outline at(V p){return resized(p,w,h,angle);}
    public static V transform(V p,V pivot,double degrees,V shift){double a=Math.toRadians(degrees%360),co=Math.cos(a),si=Math.sin(a),x=p.x-pivot.x,y=p.y-pivot.y;return new V(pivot.x+co*x-si*y+shift.x,pivot.y+si*x+co*y+shift.y);}
    private static Cubic transform(Cubic c,V shift,double angle,V pivot){return new Cubic(transform(c.a,pivot,angle,shift),transform(c.b,pivot,angle,shift),transform(c.c,pivot,angle,shift),transform(c.d,pivot,angle,shift));}
    public static Shape transform(Shape s,V pivot,double degrees,V shift){return s.map(c->transform(c,shift,degrees,pivot),s.width);}
    public Shape stamp(int stroke,double width){return new Shape(curves,closed,stroke,0,width);}
    public V point(double u){int n=curves.size();if(closed){u=u%n;if(u<0)u+=n;}else u=Math.max(0,Math.min(n,u));int i=Math.min(n-1,(int)Math.floor(u));return curves.get(i).at(u-i);}
    /** Stationary-point search over every cubic, including endpoints. */
    public double nearest(V p){double best=Double.POSITIVE_INFINITY,u=0;for(int i=0;i<curves.size();i++){Cubic c=curves.get(i);double t=CurveMath.nearest(c,p),d=c.at(t).distance(p);if(d<best){best=d;u=i+t;}}return u;}
    public boolean contains(V p){return closed&&CurveMath.contains(curves,p,FillRule.EVEN_ODD);}
    public double unwrap(double previous,double next){if(!closed)return next;int n=curves.size();return next+Math.rint((previous-next)/n)*n;}
    private static Cubic[] split(Cubic c,double t){V ab=c.a.lerp(c.b,t),bc=c.b.lerp(c.c,t),cd=c.c.lerp(c.d,t),abc=ab.lerp(bc,t),bcd=bc.lerp(cd,t),m=abc.lerp(bcd,t);return new Cubic[]{new Cubic(c.a,ab,abc,m),new Cubic(m,bcd,cd,c.d)};}
    private static Cubic slice(Cubic c,double a,double b){if(a==0&&b==1)return c;Cubic left=split(c,b)[0];return a==0?left:split(left,a/b)[1];}
    public Shape trace(double from,double to,int stroke,double width){int n=curves.size();if(!Double.isFinite(from)||!Double.isFinite(to))throw new IllegalArgumentException("Invalid trace");if(!closed){from=Math.max(0,Math.min(n,from));to=Math.max(0,Math.min(n,to));}else{double shift=Math.floor(from/n)*n;from-=shift;to-=shift;to=Math.max(from-n,Math.min(from+n,to));}boolean reverse=to<from;double a=Math.min(from,to),b=Math.max(from,to);if(b-a<1e-7)return null;List<Cubic> out=new ArrayList<>();for(int i=(int)Math.floor(a);i<Math.ceil(b);i++){double lo=Math.max(0,a-i),hi=Math.min(1,b-i);if(hi-lo>1e-10)out.add(slice(curves.get(Math.floorMod(i,n)),lo,hi));}if(reverse){Collections.reverse(out);for(int i=0;i<out.size();i++)out.set(i,out.get(i).reverse());}return out.isEmpty()?null:new Shape(out,closed&&Math.abs(b-a-n)<1e-9,stroke,0,width);}
}
