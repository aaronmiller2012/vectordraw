package com.vectordraw.core;

import java.util.*;
import static com.vectordraw.core.Geometry.*;
import static com.vectordraw.core.Document.*;

/** Line/cubic root isolation and bounded curve-pair refinement. Unresolved boxes are not snap targets. */
public final class Intersections {
    private Intersections(){}
    public static final class Result {public final List<V> points;public final boolean incomplete;Result(List<V> p,boolean incomplete){points=Collections.unmodifiableList(p);this.incomplete=incomplete;}}
    private static final class Pair {final Cubic a,b;final double al,ah,bl,bh;Pair(Cubic a,Cubic b,double al,double ah,double bl,double bh){this.a=a;this.b=b;this.al=al;this.ah=ah;this.bl=bl;this.bh=bh;}}
    private static final class Hit {final double t,u;final V p;Hit(double t,double u,V p){this.t=t;this.u=u;this.p=p;}}
    private static Bounds bounds(Cubic c){Bounds b=new Bounds();b.add(c.a);b.add(c.b);b.add(c.c);b.add(c.d);return b;}
    private static boolean overlap(Bounds a,Bounds b){return a.minX<=b.maxX&&b.minX<=a.maxX&&a.minY<=b.maxY&&b.minY<=a.maxY;}
    private static double size(Bounds b){return Math.max(b.maxX-b.minX,b.maxY-b.minY);}
    private static double cross(double ax,double ay,double bx,double by){return ax*by-ay*bx;}
    private static double magnitude(Cubic a,Cubic b){Bounds x=bounds(a),y=bounds(b);return Math.max(1,Math.max(Math.max(Math.abs(x.minX),Math.abs(x.maxX)),Math.max(Math.max(Math.abs(x.minY),Math.abs(x.maxY)),Math.max(Math.max(Math.abs(y.minX),Math.abs(y.maxX)),Math.max(Math.abs(y.minY),Math.abs(y.maxY))))));}
    private static boolean linear(Cubic c){return c.a.distance(c.d)>0&&c.b.distance(c.a.lerp(c.d,1./3))==0&&c.c.distance(c.a.lerp(c.d,2./3))==0;}
    private static boolean same(Cubic a,Cubic b){return a.a.distance(b.a)==0&&a.b.distance(b.b)==0&&a.c.distance(b.c)==0&&a.d.distance(b.d)==0;}
    private static void add(List<Hit> hits,Hit h){for(Hit q:hits)if(Math.abs(h.t-q.t)<=1e-10&&Math.abs(h.u-q.u)<=1e-10)return;hits.add(h);}
    /** The line's signed distance from a cubic is itself a cubic. Monotone intervals isolate distinct roots. */
    private static boolean lineCurve(Cubic l,Cubic c,boolean swap,List<Hit> hits,double eps){
        double len=l.a.distance(l.d),x=(l.d.x-l.a.x)/len,y=(l.d.y-l.a.y)/len;
        V[] v={c.a,c.b,c.c,c.d};double[] f=new double[4];for(int i=0;i<4;i++)f[i]=cross(x,y,v[i].x-l.a.x,v[i].y-l.a.y);
        if(Arrays.stream(f).allMatch(z->Math.abs(z)<=eps))return true;
        double[] cuts=CurveMath.breaks(f[0],f[1],f[2],f[3]);List<Double> roots=new ArrayList<>();boolean uncertain=false;
        for(int i=0;i<cuts.length;i++){double t=cuts[i],z=CurveMath.eval(f[0],f[1],f[2],f[3],t);if(z==0||(i==0||i==cuts.length-1)&&Math.abs(z)<=eps){if(z!=0)uncertain=true;else roots.add(t);}else if(Math.abs(z)<=eps)uncertain=true;
            if(i==0)continue;double lo=cuts[i-1],a=CurveMath.eval(f[0],f[1],f[2],f[3],lo);if(a!=0&&z!=0&&(a>0)!=(z>0)){if(Math.abs(a)<=eps||Math.abs(z)<=eps)uncertain=true;else roots.add(CurveMath.root(f[0],f[1],f[2],f[3],lo,t));}}
        for(double u:roots){V p=c.at(u);double t=((p.x-l.a.x)*x+(p.y-l.a.y)*y)/len;if(t>=0&&t<=1)hits.add(swap?new Hit(u,t,p):new Hit(t,u,p));else if(t>=-eps/len&&t<=1+eps/len)uncertain=true;}
        return uncertain;
    }
    private static double deriv(double a,double b,double c,double d,double t){double u=1-t;return 3*(u*u*(b-a)+2*u*t*(c-b)+t*t*(d-c));}
    private static Hit refine(Cubic a,Cubic b,Pair p,double eps){
        double t=(p.al+p.ah)/2,u=(p.bl+p.bh)/2;
        for(int i=0;i<24;i++){
            V x=a.at(t),y=b.at(u);double rx=x.x-y.x,ry=x.y-y.y,ax=deriv(a.a.x,a.b.x,a.c.x,a.d.x,t),ay=deriv(a.a.y,a.b.y,a.c.y,a.d.y,t),bx=deriv(b.a.x,b.b.x,b.c.x,b.d.x,u),by=deriv(b.a.y,b.b.y,b.c.y,b.d.y,u),det=cross(ax,ay,bx,by),scale=Math.hypot(ax,ay)*Math.hypot(bx,by);
            if(scale==0||Math.abs(det)<=scale*1e-10)return null;
            double dt=-cross(rx,ry,bx,by)/det,du=-cross(rx,ry,ax,ay)/det;
            if(Math.hypot(rx,ry)<=eps&&Math.abs(dt)<=1e-12&&Math.abs(du)<=1e-12)return new Hit(t,u,x.lerp(y,.5));
            double nt=t+dt,nu=u+du;if(nt<0||nt>1||nu<0||nu>1)return null;t=nt;u=nu;
        }return null;
    }
    /** Sufficient contraction screen for a whole leaf around a refined transverse root.
     * Uses a global second-derivative bound and a safety margin for finite precision.
     * This is not directed-rounding interval arithmetic; uncertain leaves stay incomplete. */
    private static double curvatureBound(Cubic c){return 6*Math.max(Math.hypot((c.c.x-c.b.x)-(c.b.x-c.a.x),(c.c.y-c.b.y)-(c.b.y-c.a.y)),Math.hypot((c.d.x-c.c.x)-(c.c.x-c.b.x),(c.d.y-c.c.y)-(c.c.y-c.b.y)));}
    private static boolean screened(Cubic a,Cubic b,Pair leaf,Hit h,double eps){
        double r=Math.max(Math.max(Math.abs(h.t-leaf.al),Math.abs(h.t-leaf.ah)),Math.max(Math.abs(h.u-leaf.bl),Math.abs(h.u-leaf.bh)))+1e-10;
        if(h.t-r<0||h.t+r>1||h.u-r<0||h.u+r>1)return false;
        double ax=deriv(a.a.x,a.b.x,a.c.x,a.d.x,h.t),ay=deriv(a.a.y,a.b.y,a.c.y,a.d.y,h.t),bx=deriv(b.a.x,b.b.x,b.c.x,b.d.x,h.u),by=deriv(b.a.y,b.b.y,b.c.y,b.d.y,h.u),det=Math.abs(cross(ax,ay,bx,by));if(det==0)return false;
        double inv=Math.max(Math.abs(bx)+Math.abs(by),Math.abs(ax)+Math.abs(ay))/det;
        double q=inv*(curvatureBound(a)+curvatureBound(b))*r;
        return q<.25&&inv*(a.at(h.t).distance(b.at(h.u))+eps)<r*.25;
    }
    public static Result find(Shape a,Shape b,double tol){
        if(!Double.isFinite(tol)||tol<1e-6||tol>1)throw new IllegalArgumentException("Intersection tolerance 0.000001–1 mm");
        List<V> out=new ArrayList<>();boolean incomplete=false;int work=0;List<Cubic> aa=a.edges(),bb=b.edges();if((long)aa.size()*bb.size()>100000)return new Result(out,true);
        ArrayDeque<Pair> stack=new ArrayDeque<>();
        for(Cubic x:aa)for(Cubic y:bb){if(!overlap(bounds(x),bounds(y)))continue;if(same(x,y)||same(x,y.reverse())){incomplete=true;continue;}
            double eps=16*Math.ulp(magnitude(x,y));List<Hit> hits=new ArrayList<>();
            if(linear(x))incomplete|=lineCurve(x,y,false,hits,eps);
            else if(linear(y))incomplete|=lineCurve(y,x,true,hits,eps);
            else{
                // Nonlinear pairs use small parameter boxes, not a coordinate-radius merge.
                stack.push(new Pair(x,y,0,1,0,1));while(!stack.isEmpty()){
                    if(++work>100000)return new Result(out,true);Pair p=stack.pop();Bounds u=bounds(p.a),v=bounds(p.b);if(!overlap(u,v))continue;
                    double su=size(u),sv=size(v);if((p.ah-p.al<=1e-7&&p.bh-p.bl<=1e-7)||(su<=eps&&sv<=eps)){
                        Hit h=refine(x,y,p,eps);if(h!=null&&screened(x,y,p,h,eps))add(hits,h);else incomplete=true;continue;}
                    if(su>=sv&&p.ah-p.al>1e-7||p.bh-p.bl<=1e-7){Cubic[] q=PathEditing.split(p.a,.5);double m=(p.al+p.ah)*.5;stack.push(new Pair(q[0],p.b,p.al,m,p.bl,p.bh));stack.push(new Pair(q[1],p.b,m,p.ah,p.bl,p.bh));}
                    else{Cubic[] q=PathEditing.split(p.b,.5);double m=(p.bl+p.bh)*.5;stack.push(new Pair(p.a,q[0],p.al,p.ah,p.bl,m));stack.push(new Pair(p.a,q[1],p.al,p.ah,m,p.bh));}
                }
            }
            for(Hit h:hits){boolean duplicate=false;for(V p:out)if(p.distance(h.p)<=eps){if(p.distance(h.p)>0&&h.t>1e-10&&h.t<1-1e-10&&h.u>1e-10&&h.u<1-1e-10)incomplete=true;duplicate=true;break;}if(!duplicate){if(out.size()>=256)return new Result(out,true);out.add(h.p);}}
        }return new Result(out,incomplete);
    }
}
