package com.vectordraw.core;

import java.math.BigDecimal;
import java.util.*;
import static com.vectordraw.core.Geometry.*;
import static com.vectordraw.core.Document.*;

/** Conservative polygon topology checks. Exact-double orientation fallback handles cancellation. */
public final class PolygonSafety {
    private PolygonSafety(){}
    public static int orientation(V a,V b,V c){
        double x=(b.x-a.x)*(c.y-a.y),y=(b.y-a.y)*(c.x-a.x),d=x-y;
        if(Math.abs(d)>8*Math.ulp(Math.abs(x)+Math.abs(y)))return d>0?1:-1;
        BigDecimal ax=new BigDecimal(a.x),ay=new BigDecimal(a.y);
        return new BigDecimal(b.x).subtract(ax).multiply(new BigDecimal(c.y).subtract(ay)).subtract(new BigDecimal(b.y).subtract(ay).multiply(new BigDecimal(c.x).subtract(ax))).signum();
    }
    private static boolean on(V a,V b,V c){return c.x>=Math.min(a.x,b.x)&&c.x<=Math.max(a.x,b.x)&&c.y>=Math.min(a.y,b.y)&&c.y<=Math.max(a.y,b.y);}
    private static boolean crosses(V a,V b,V c,V d){
        if(Math.max(a.x,b.x)<Math.min(c.x,d.x)||Math.max(c.x,d.x)<Math.min(a.x,b.x)||Math.max(a.y,b.y)<Math.min(c.y,d.y)||Math.max(c.y,d.y)<Math.min(a.y,b.y))return false;
        int x=orientation(a,b,c),y=orientation(a,b,d),z=orientation(c,d,a),w=orientation(c,d,b);
        return x*y<0&&z*w<0||x==0&&on(a,b,c)||y==0&&on(a,b,d)||z==0&&on(c,d,a)||w==0&&on(c,d,b);
    }
    private static final class Edge {final V a,b;final int contour,index,n;Edge(V a,V b,int c,int i,int n){this.a=a;this.b=b;contour=c;index=i;this.n=n;}double left(){return Math.min(a.x,b.x);}double right(){return Math.max(a.x,b.x);}boolean adjacent(Edge e){int diff=Math.abs(index-e.index);return contour==e.contour&&(diff==1||diff==n-1);}}
    /** Closed polygon(s) with explicit or implicit last edge. False also means work limit. */
    public static boolean simple(List<List<V>> contours){
        List<Edge> edges=new ArrayList<>();int k=0;
        for(List<V> q:contours){int n=q.size();if(n>1&&q.get(0).distance(q.get(n-1))==0)n--;if(n<3)return false;
            for(int i=0;i<n;i++){V a=q.get(i),b=q.get((i+1)%n),c=q.get((i+2)%n);if(a.distance(b)==0||orientation(a,b,c)==0&&((b.x-a.x)*(c.x-b.x)+(b.y-a.y)*(c.y-b.y))<0)return false;edges.add(new Edge(a,b,k,i,n));}k++;}
        edges.sort(Comparator.comparingDouble(Edge::left));int work=0;
        for(int i=0;i<edges.size();i++){Edge a=edges.get(i);for(int j=i+1;j<edges.size();j++){Edge b=edges.get(j);if(b.left()>a.right())break;if(++work>250000)return false;if(!a.adjacent(b)&&crosses(a.a,a.b,b.a,b.b))return false;}}
        return true;
    }
    /** Filled cutter contours may not self-cross or touch another contour. Bounded approximation, not a proof of cut safety. */
    public static void requireCutBoundary(Shape s){
        if(!s.closed){if((s.fill>>>24)!=0)throw new IllegalArgumentException("Filled cutter paths must be closed");return;}
        List<List<V>> paths=PrecisionEdit.flatten(s,PrecisionEdit.FLATNESS);
        if(!simple(paths))throw new IllegalArgumentException("Unresolved or intersecting cut boundaries; simplify or union the artwork before cutter export");
        if(s.fillRule==FillRule.NON_ZERO&&(s.fill>>>24)!=0&&paths.size()>1){
            for(int i=0;i<paths.size();i++){
                V probe=paths.get(i).get(0);int w=0,own=0;List<V> q=paths.get(i);V o=q.get(0);double area=0;
                for(int j=1;j<q.size();j++)area+=(q.get(j-1).x-o.x)*(q.get(j).y-o.y)-(q.get(j-1).y-o.y)*(q.get(j).x-o.x);
                own=area>0?1:-1;
                for(int j=0;j<s.contours.size();j++)if(j!=i){Contour t=s.contours.get(j);for(Cubic c:t.curves)w+=CurveMath.winding(c,probe);V a=t.curves.get(0).a,b=t.curves.get(t.curves.size()-1).d;if(a.distance(b)>0)w+=CurveMath.winding(Cubic.line(b,a),probe);}
                if(w!=0&&w+own!=0)throw new IllegalArgumentException("Redundant nonzero winding boundary; resolve the filled region before cutting");
            }
        }
    }
}
