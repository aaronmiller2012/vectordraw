package com.vectordraw.core;

import java.util.*;
import static com.vectordraw.core.Geometry.*;
import static com.vectordraw.core.Document.*;

/** Double-precision scalar Bézier predicates; monotone intervals isolate ray crossings. */
public final class CurveMath {
    private CurveMath(){}
    static double eval(double a,double b,double c,double d,double t){
        if(t==0)return a;if(t==1)return d;
        double ab=a+(b-a)*t,bc=b+(c-b)*t,cd=c+(d-c)*t;
        double u=ab+(bc-ab)*t,v=bc+(cd-bc)*t;return u+(v-u)*t;
    }
    static double[] extrema(double a,double b,double c,double d){
        double u=b-a,v=c-b,w=d-c,A=u-2*v+w,B=2*(v-u),C=u;
        double scale=Math.max(Math.abs(A),Math.max(Math.abs(B),Math.abs(C)));
        if(scale==0)return new double[0];A/=scale;B/=scale;C/=scale;
        double[] r=new double[2];int n=0;
        if(A==0){if(B!=0){double t=-C/B;if(t>0&&t<1)r[n++]=t;}}
        else{double disc=B*B-4*A*C;if(disc>=0){double q=-.5*(B+Math.copySign(Math.sqrt(disc),B));double x=q/A,y=q==0?-B/(2*A):C/q;if(x>0&&x<1)r[n++]=x;if(y>0&&y<1&&y!=x)r[n++]=y;}}
        Arrays.sort(r,0,n);return Arrays.copyOf(r,n);
    }
    static double[] breaks(double a,double b,double c,double d){double[] r=extrema(a,b,c,d),q=new double[r.length+2];System.arraycopy(r,0,q,1,r.length);q[q.length-1]=1;return q;}
    static double root(double a,double b,double c,double d,double lo,double hi){
        double f=eval(a,b,c,d,lo);if(f==0)return lo;if(eval(a,b,c,d,hi)==0)return hi;
        for(int i=0;i<60;i++){double m=(lo+hi)*.5;if(m==lo||m==hi)break;double g=eval(a,b,c,d,m);if(g==0)return m;if((g>0)==(f>0)){lo=m;f=g;}else hi=m;}return (lo+hi)*.5;
    }
    /** Half-open Y intervals avoid double-counting shared vertices; extrema contribute opposite signs. */
    static int winding(Cubic c,V p){
        if(p.y<Math.min(Math.min(c.a.y,c.b.y),Math.min(c.c.y,c.d.y))||p.y>Math.max(Math.max(c.a.y,c.b.y),Math.max(c.c.y,c.d.y))||p.x>=Math.max(Math.max(c.a.x,c.b.x),Math.max(c.c.x,c.d.x)))return 0;
        double a=c.a.y-p.y,b=c.b.y-p.y,k=c.c.y-p.y,d=c.d.y-p.y;double[] cuts=breaks(a,b,k,d);int w=0;
        for(int i=1;i<cuts.length;i++){double lo=cuts[i-1],hi=cuts[i],yl=eval(a,b,k,d,lo),yh=eval(a,b,k,d,hi);if((yl>0)==(yh>0))continue;double t=root(a,b,k,d,lo,hi);if(eval(c.a.x-p.x,c.b.x-p.x,c.c.x-p.x,c.d.x-p.x,t)>0)w+=yh>yl?1:-1;}return w;
    }
    public static boolean contains(List<Cubic> curves,V p,FillRule rule){int w=0;for(Cubic c:curves)w+=winding(c,p);V a=curves.get(0).a,b=curves.get(curves.size()-1).d;if(a.distance(b)>0)w+=winding(Cubic.line(b,a),p);return rule==FillRule.EVEN_ODD?(w&1)!=0:w!=0;}
    public static boolean contains(Shape s,V p){if(!s.closed)return false;int w=0;for(Contour t:s.contours){for(Cubic c:t.curves)w+=winding(c,p);V a=t.curves.get(0).a,b=t.curves.get(t.curves.size()-1).d;if(a.distance(b)>0)w+=winding(Cubic.line(b,a),p);}return s.fillRule==FillRule.EVEN_ODD?(w&1)!=0:w!=0;}
    /** Tight axis-aligned bounds (within floating-point arithmetic). Keep hull bounds for conservative preflight. */
    public static Bounds tightBounds(Shape s){Bounds b=new Bounds();for(Contour t:s.contours)for(Cubic c:t.curves){b.add(c.a);b.add(c.d);for(double u:extrema(c.a.x,c.b.x,c.c.x,c.d.x))b.add(c.at(u));for(double u:extrema(c.a.y,c.b.y,c.c.y,c.d.y))b.add(c.at(u));}return b;}
    /** Global closest point: stationary roots of squared distance, isolated using derivative recursion. */
    public static double nearest(Cubic c,V p){
        double[] x=power(c.a.x-p.x,c.b.x-p.x,c.c.x-p.x,c.d.x-p.x),y=power(c.a.y-p.y,c.b.y-p.y,c.c.y-p.y,c.d.y-p.y),f=new double[6];
        for(int i=0;i<4;i++)for(int j=1;j<4;j++)f[i+j-1]+=j*(x[i]*x[j]+y[i]*y[j]);
        double best=c.a.distance(p),t=0,dd=c.d.distance(p);if(dd<best){best=dd;t=1;}
        for(double u:polynomialRoots(f)){dd=c.at(u).distance(p);if(dd<best){best=dd;t=u;}}return t;
    }
    static double[] power(double a,double b,double c,double d){return new double[]{a,3*(b-a),3*((c-b)-(b-a)),(d-c)-2*(c-b)+(b-a)};}
    static double poly(double[] p,double t){double v=0;for(int i=p.length-1;i>=0;i--)v=v*t+p[i];return v;}
    private static List<Double> polynomialRoots(double[] p){
        int n=p.length-1;while(n>0&&p[n]==0)n--;List<Double> out=new ArrayList<>();if(n==0)return out;
        if(n==1){double t=-p[0]/p[1];if(t>0&&t<1)out.add(t);return out;}
        double[] derivative=new double[n];double scale=0;for(int i=0;i<=n;i++){scale+=Math.abs(p[i]);if(i>0)derivative[i-1]=i*p[i];}
        List<Double> cuts=polynomialRoots(derivative);cuts.add(0,0.);cuts.add(1.);double eps=32*Math.ulp(scale);
        for(int i=1;i<cuts.size();i++){double lo=cuts.get(i-1),hi=cuts.get(i),a=poly(p,lo),b=poly(p,hi);if(i>1&&Math.abs(a)<=eps)out.add(lo);if(a==0||b==0||(a>0)==(b>0))continue;for(int k=0;k<60;k++){double m=(lo+hi)*.5;if(m==lo||m==hi)break;double v=poly(p,m);if(v==0){lo=hi=m;break;}if((v>0)==(a>0)){lo=m;a=v;}else hi=m;}out.add((lo+hi)*.5);}return out;
    }
}
