package com.vectordraw.core;

import java.util.*;

/** Document geometry in millimetres; no Android or float dependencies. */
public final class Geometry {
    private Geometry() {}
    public static final class V {
        public final double x,y;
        public V(double x,double y) { if(!Double.isFinite(x)||!Double.isFinite(y)||Math.abs(x)>1e7||Math.abs(y)>1e7) throw new IllegalArgumentException("Coordinate out of range"); this.x=x;this.y=y; }
        public V add(V b){return new V(x+b.x,y+b.y);} public V sub(V b){return new V(x-b.x,y-b.y);} public V mul(double k){return new V(x*k,y*k);}
        public double distance(V b){return Math.hypot(x-b.x,y-b.y);}
        public V lerp(V b,double t){return new V(x+(b.x-x)*t,y+(b.y-y)*t);}
    }
    public static final class Cubic {
        public final V a,b,c,d;
        public Cubic(V a,V b,V c,V d){this.a=a;this.b=b;this.c=c;this.d=d;}
        public static Cubic line(V a,V d){return new Cubic(a,a.lerp(d,1.0/3),a.lerp(d,2.0/3),d);}
        public Cubic shift(V p){return new Cubic(a.add(p),b.add(p),c.add(p),d.add(p));}
        public Cubic reverse(){return new Cubic(d,c,b,a);}
        public V at(double t){
            // Convex interpolation for t in [0,1] is bounded by the control polygon.
            // Retain legacy validation for extrapolation and invalid parameters.
            if(!(t>=0&&t<=1))return a.lerp(b,t).lerp(b.lerp(c,t),t).lerp(b.lerp(c,t).lerp(c.lerp(d,t),t),t);
            double abx=a.x+(b.x-a.x)*t, aby=a.y+(b.y-a.y)*t;
            double bcx=b.x+(c.x-b.x)*t, bcy=b.y+(c.y-b.y)*t;
            double cdx=c.x+(d.x-c.x)*t, cdy=c.y+(d.y-c.y)*t;
            double ux=abx+(bcx-abx)*t, uy=aby+(bcy-aby)*t;
            double vx=bcx+(cdx-bcx)*t, vy=bcy+(cdy-bcy)*t;
            return new V(ux+(vx-ux)*t,uy+(vy-uy)*t);
        }
        public Cubic point(int k,V p){switch(k){case 0:return new Cubic(p,b,c,d);case 1:return new Cubic(a,p,c,d);case 2:return new Cubic(a,b,p,d);case 3:return new Cubic(a,b,c,p);default:throw new IllegalArgumentException();}}
    }
    public static final class Bounds {
        public double minX=Double.POSITIVE_INFINITY,minY=Double.POSITIVE_INFINITY,maxX=Double.NEGATIVE_INFINITY,maxY=Double.NEGATIVE_INFINITY;
        public void add(V p){minX=Math.min(minX,p.x);minY=Math.min(minY,p.y);maxX=Math.max(maxX,p.x);maxY=Math.max(maxY,p.y);}
    }
    /** RDP with bounded input, iterative stack; preserves endpoints and uses segment distance. */
    public static List<V> simplify(List<V> pts,double tolerance){
        int n=pts.size();if(n<3)return new ArrayList<>(pts);boolean[] keep=new boolean[n];keep[0]=keep[n-1]=true;ArrayDeque<int[]> q=new ArrayDeque<>();q.push(new int[]{0,n-1});
        while(!q.isEmpty()){int[] s=q.pop();int k=-1;double max=tolerance;for(int i=s[0]+1;i<s[1];i++){double d=segmentDistance(pts.get(i),pts.get(s[0]),pts.get(s[1]));if(d>max){max=d;k=i;}}if(k>=0){keep[k]=true;q.push(new int[]{s[0],k});q.push(new int[]{k,s[1]});}}
        List<V> out=new ArrayList<>();for(int i=0;i<n;i++)if(keep[i])out.add(pts.get(i));return out;
    }
    public static double segmentDistance(V p,V a,V b){double x=b.x-a.x,y=b.y-a.y,den=x*x+y*y;double t=den==0?0:Math.max(0,Math.min(1,((p.x-a.x)*x+(p.y-a.y)*y)/den));return Math.hypot(p.x-a.x-t*x,p.y-a.y-t*y);}
    public static V snap(V p,double step,double tolerance){if(!Double.isFinite(step)||step<=0)return p;V q=new V(Math.rint(p.x/step)*step,Math.rint(p.y/step)*step);return p.distance(q)<=tolerance?q:p;}
}
