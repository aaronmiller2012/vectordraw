package com.vectordraw.core;
import java.util.*;
import static com.vectordraw.core.Geometry.*;
import static com.vectordraw.core.Document.*;

/** Bounded planar arrangement of flattened centerlines. No implicit artboard closure. Collinear overlapping segments merge. */
public final class RegionFill {
    private RegionFill(){}
    private static final double EPS=1e-7;
    /** Message when no closed boundary surrounds the seed; RepeatEdits widens its search on this one alone. */
    public static final String OPEN="No bounded region at this point";
    private static final class Edge {final V a,b;final List<Double> ts=new ArrayList<>(Arrays.asList(0.,1.));Edge(V a,V b){this.a=a;this.b=b;}}
    private static double cross(V a,V b){return a.x*b.y-a.y*b.x;}
    private static double dot(V a,V b){return a.x*b.x+a.y*b.y;}
    private static void intersect(Edge a,Edge b){V u=a.b.sub(a.a),v=b.b.sub(b.a),w=b.a.sub(a.a);double den=cross(u,v),lu=a.a.distance(a.b),lv=b.a.distance(b.b);if(Math.abs(den)<=1e-12*lu*lv){if(!PrecisionEdit.overlap(segmentBounds(a),segmentBounds(b),EPS))return;int oa=PolygonSafety.orientation(a.a,a.b,b.a),ob=PolygonSafety.orientation(a.a,a.b,b.b),oc=PolygonSafety.orientation(b.a,b.b,a.a),od=PolygonSafety.orientation(b.a,b.b,a.b);if(oa*ob>0||oc*od>0)return;if(oa!=0||ob!=0||oc!=0||od!=0)throw new IllegalArgumentException("Nearly parallel region boundaries are numerically ambiguous; isolate or adjust paths");double t=dot(w,u)/dot(u,u),s=dot(b.b.sub(a.a),u)/dot(u,u),r=dot(a.a.sub(b.a),v)/dot(v,v),q=dot(a.b.sub(b.a),v)/dot(v,v);/* Collinear overlap (a retraced stroke, a duplicated outline): split each segment at the other's ends. The shared pieces then join the same two nodes, and links are sets, so they merge into one boundary. */if(t>0&&t<1)a.ts.add(t);if(s>0&&s<1)a.ts.add(s);if(r>0&&r<1)b.ts.add(r);if(q>0&&q<1)b.ts.add(q);return;}double t=cross(w,v)/den,s=cross(w,u)/den;if(t>=-EPS/lu&&t<=1+EPS/lu&&s>=-EPS/lv&&s<=1+EPS/lv){a.ts.add(Math.max(0,Math.min(1,t)));b.ts.add(Math.max(0,Math.min(1,s)));}}
    private static Bounds segmentBounds(Edge e){Bounds b=new Bounds();b.add(e.a);b.add(e.b);return b;}
    private static int node(List<V> nodes,V p){for(int i=0;i<nodes.size();i++)if(nodes.get(i).distance(p)<=EPS)return i;if(nodes.size()>=4000)throw new IllegalArgumentException("Too many intersections");nodes.add(p);return nodes.size()-1;}
    private static long key(int a,int b){return ((long)a<<32)|(b&0xffffffffL);}
    private static boolean inside(List<V> q,V p){boolean in=false;for(int i=0,j=q.size()-1;i<q.size();j=i++){V a=q.get(i),b=q.get(j);if((a.y>p.y)!=(b.y>p.y)&&p.x<(b.x-a.x)*(p.y-a.y)/(b.y-a.y)+a.x)in=!in;}return in;}
    private static double area(List<V> q){V origin=q.get(0);double n=0;for(int i=0;i<q.size();i++)n+=cross(q.get(i).sub(origin),q.get((i+1)%q.size()).sub(origin));return n/2;}
    private static boolean nested(List<V> outer,List<V> inner){for(V p:inner){if(!inside(outer,p))return false;for(int i=0;i<outer.size();i++)if(segmentDistance(p,outer.get(i),outer.get((i+1)%outer.size()))<=EPS)return false;}return true;}
    public static Shape at(List<Shape> paths,V seed,int color){if((color>>>24)==0)throw new IllegalArgumentException("Choose a visible fill");List<Edge> edges=new ArrayList<>();for(Shape s:paths)for(List<V> q:PrecisionEdit.flatten(s,PrecisionEdit.FLATNESS))for(int i=1;i<q.size();i++){V a=q.get(i-1),b=q.get(i);if(a.distance(b)<=EPS)continue;if(segmentDistance(seed,a,b)<=PrecisionEdit.FLATNESS*2)throw new IllegalArgumentException("Tap farther from a boundary");if(edges.size()>=1000)throw new IllegalArgumentException("Region complexity limit; isolate fewer paths");edges.add(new Edge(a,b));}for(int i=0;i<edges.size();i++)for(int j=0;j<i;j++)intersect(edges.get(i),edges.get(j));List<V> nodes=new ArrayList<>();List<Set<Integer>> links=new ArrayList<>();int pieces=0;for(Edge e:edges){Collections.sort(e.ts);int prev=-1;for(double t:e.ts){int n=node(nodes,e.a.lerp(e.b,t));while(links.size()<nodes.size())links.add(new HashSet<>());if(prev>=0&&prev!=n){if(++pieces>6000)throw new IllegalArgumentException("Too many region edges");links.get(prev).add(n);links.get(n).add(prev);}prev=n;}}
        ArrayDeque<Integer> leaves=new ArrayDeque<>();for(int i=0;i<links.size();i++)if(links.get(i).size()==1)leaves.add(i);while(!leaves.isEmpty()){int i=leaves.remove();if(links.get(i).size()!=1)continue;int j=links.get(i).iterator().next();links.get(i).clear();links.get(j).remove(i);if(links.get(j).size()==1)leaves.add(j);}
        List<List<Integer>> ordered=new ArrayList<>();for(int i=0;i<nodes.size();i++){V o=nodes.get(i);List<Integer> ns=new ArrayList<>(links.get(i));ns.sort(Comparator.comparingDouble(j->Math.atan2(nodes.get(j).y-o.y,nodes.get(j).x-o.x)));ordered.add(ns);}Set<Long> seen=new HashSet<>();List<List<V>> faces=new ArrayList<>(),exteriors=new ArrayList<>();for(int i=0;i<nodes.size();i++)for(int j:ordered.get(i)){if(seen.contains(key(i,j)))continue;List<V> q=new ArrayList<>();Set<Integer> unique=new HashSet<>();boolean simple=true;int a=i,b=j;while(!seen.contains(key(a,b))){seen.add(key(a,b));q.add(nodes.get(a));simple&=unique.add(a);List<Integer> ns=ordered.get(b);int k=ns.indexOf(a);int next=ns.get((k+ns.size()-1)%ns.size());a=b;b=next;}if(a!=i||b!=j)throw new IllegalArgumentException("Ambiguous region topology");if(q.size()>=3){double signed=area(q);if(signed>EPS){if(!simple){if(inside(q,seed))throw new IllegalArgumentException("Region has a bridge or touching boundary; split it first");}else faces.add(q);}else if(signed<-EPS){exteriors.add(q);}if(faces.size()+exteriors.size()>512)throw new IllegalArgumentException("Too many bounded faces; isolate fewer paths");}}
        List<V> selected=null;for(List<V> f:faces)if(inside(f,seed)&&(selected==null||area(f)<area(selected)))selected=f;if(selected==null)throw new IllegalArgumentException(OPEN);List<List<V>> holes=new ArrayList<>();exteriors.sort((a,b)->Double.compare(Math.abs(area(b)),Math.abs(area(a))));for(List<V> f:exteriors){if(!nested(selected,f))continue;boolean enclosed=false;for(List<V> g:holes)if(nested(g,f)){enclosed=true;break;}if(!enclosed){if(new HashSet<>(f).size()!=f.size())throw new IllegalArgumentException("Touching nested boundaries; split them first");holes.add(f);}}List<Contour> contours=new ArrayList<>();contours.add(PrecisionEdit.polygon(selected).contours.get(0));for(List<V> h:holes)contours.add(PrecisionEdit.polygon(h).contours.get(0));return new Shape(contours,FillRule.EVEN_ODD,0,color,1);
    }
    /** Bounds and filled area must agree this closely for a refill to recolour an earlier fill of the same region. */
    public static final double SAME_REGION=1e-4;
    /**
     * Fill the bounded region under p. If the layer already holds an unstroked fill of that same region (bounds and area within
     * SAME_REGION), that fill is recoloured in place, so repeated fills do not stack duplicates. A refill in the same colour
     * returns d unchanged.
     */
    public static Document fill(Document d,int li,V p,int color){
        Layer l=PathEditing.editable(d,li);List<Shape> boundaries=new ArrayList<>();for(Shape s:l.shapes)if((s.stroke>>>24)!=0)boundaries.add(s);
        Shape face=at(boundaries,p,color);List<Shape> q=new ArrayList<>(l.shapes);
        int same=sameRegion(q,face);
        if(same>=0){
            Shape old=q.get(same);if(old.fill==color&&old.gradient==null)return d;
            q.set(same,old.withFill(color));return d.layer(li,l.shapes(q));
        }
        int insert=0;while(insert<q.size()&&(q.get(insert).stroke>>>24)==0)insert++;q.add(insert,face);return d.layer(li,l.shapes(q));
    }
    /** Topmost unstroked, filled, untexted shape matching face's contour count, bounds and area; -1 when none. */
    static int sameRegion(List<Shape> shapes,Shape face){
        Bounds f=face.bounds();double area=area(face);
        for(int i=shapes.size()-1;i>=0;i--){
            Shape s=shapes.get(i);
            if((s.stroke>>>24)!=0||(s.fill>>>24)==0&&s.gradient==null||s.text!=null||s.contours.size()!=face.contours.size()||!s.closed)continue;
            Bounds b=s.bounds();
            if(Math.abs(b.minX-f.minX)>SAME_REGION||Math.abs(b.minY-f.minY)>SAME_REGION||Math.abs(b.maxX-f.maxX)>SAME_REGION||Math.abs(b.maxY-f.maxY)>SAME_REGION)continue;
            if(Math.abs(area(s)-area)<=SAME_REGION*Math.max(1,area))return i;
        }
        return -1;
    }
    /** Even-odd filled area of the flattened contours: the outer face minus its holes for region fills. */
    static double area(Shape s){
        List<List<V>> rings=PrecisionEdit.flatten(s,PrecisionEdit.FLATNESS);
        double total=0;
        for(List<V> q:rings){
            double a=Math.abs(area(q));boolean hole=false;
            for(List<V> other:rings)if(other!=q&&!other.isEmpty()&&inside(other,q.get(0)))hole=!hole;
            total+=hole?-a:a;
        }
        return total;
    }
}
