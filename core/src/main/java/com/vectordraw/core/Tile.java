package com.vectordraw.core;
import java.util.*;
import static com.vectordraw.core.Geometry.*;
/**
 * Rectangular p1 tile. Two canonical edges (top and left); the bottom and right edges are derived by exact
 * translation and never stored, so a seam can never open. Edges are either the original two-handle bends or
 * custom multi-segment paths whose ends are fixed to the tile corners.
 */
public final class Tile {
  public static final int MAX_EDGE_SEGMENTS=64;
  public final double w,h;
  public final int cols,rows;
  private final double[] bend;
  /** Custom canonical edges, or null for bend edges. Top runs (0,0)→(w,0); left runs (0,0)→(0,h). */
  private final List<Cubic> topPath,leftPath;
  public Tile(double w,double h,int cols,int rows,double... bend){
    this(w,h,cols,rows,bend,null,null);
  }
  private Tile(double w,double h,int cols,int rows,double[] bend,List<Cubic> top,List<Cubic> left){
    if(!Double.isFinite(w)||!Double.isFinite(h)||w<1||h<1||w>1000||h>1000||cols<1||cols>12||rows<1||rows>12||bend.length!=4)throw new IllegalArgumentException("Tile dimensions out of range");
    this.w=w;
    this.h=h;
    this.cols=cols;
    this.rows=rows;
    this.bend=bend.clone();
    for(double b:bend)if(!Double.isFinite(b)||Math.abs(b)>.12)throw new IllegalArgumentException("Edge bend exceeds safe range");
    if((top==null)!=(left==null))throw new IllegalArgumentException("Both custom edges are required");
    if(top==null){
      topPath=leftPath=null;
      return;
    }
    topPath=edge(top,new V(w,0),true);
    leftPath=edge(left,new V(0,h),false);
    if(!PolygonSafety.simple(Collections.singletonList(flatten(boundary(),12))))throw new IllegalArgumentException("Edges cross; the tile boundary must not intersect itself");
  }
  private List<Cubic> edge(List<Cubic> e,V end,boolean horizontal){
    if(e.isEmpty()||e.size()>MAX_EDGE_SEGMENTS)throw new IllegalArgumentException("Edge needs 1–"+MAX_EDGE_SEGMENTS+" segments");
    if(!same(e.get(0).a,new V(0,0))||!same(e.get(e.size()-1).d,end))throw new IllegalArgumentException("Edge ends must stay on the tile corners");
    for(int i=0;i<e.size();i++){
      Cubic c=e.get(i);
      if(i>0&&!same(e.get(i-1).d,c.a))throw new IllegalArgumentException("Edge segments must be connected");
      for(V p:Arrays.asList(c.a,c.b,c.c,c.d)){
        double along=horizontal?p.x/w:p.y/h,across=horizontal?p.y/h:p.x/w;
        if(!Double.isFinite(along)||!Double.isFinite(across)||along<-.25||along>1.25||Math.abs(across)>.45)throw new IllegalArgumentException("Edge point outside the safe band (45% of the tile across, 25% beyond the corners)");
      }
    }
    return Collections.unmodifiableList(new ArrayList<>(e));
  }
  private static boolean same(V a,V b){
    return a.x==b.x&&a.y==b.y;
  }
  static List<V> flatten(List<Cubic> curves,int steps){
    List<V> out=new ArrayList<>();
    for(Cubic c:curves)for(int k=0;k<steps;k++)out.add(c.at(k/(double)steps));
    return out;
  }
  public static Tile sample(){
    return new Tile(40,40,3,3,.10,-.08,-.08,.10);
  }
  public double bend(int k){
    return bend[k];
  }
  public double limit(){
    return .12*Math.min(w,h);
  }
  public V offset(long i,long j){
    return new V(i*w,j*h);
  }
  /** True when the edges are custom paths rather than the two-handle bends. */
  public boolean custom(){
    return topPath!=null;
  }
  /** The two-handle bend form of the top edge (ignores custom paths). */
  public Cubic top(){
    double s=Math.min(w,h);
    return new Cubic(new V(0,0),new V(w/3,bend[0]*s),new V(2*w/3,bend[1]*s),new V(w,0));
  }
  /** The two-handle bend form of the left edge (ignores custom paths). */
  public Cubic left(){
    double s=Math.min(w,h);
    return new Cubic(new V(0,0),new V(bend[2]*s,h/3),new V(bend[3]*s,2*h/3),new V(0,h));
  }
  /** Canonical top edge, (0,0)→(w,0). The bottom edge is this path translated by (0,h). */
  public List<Cubic> topEdge(){
    return custom()?topPath:Collections.singletonList(top());
  }
  /** Canonical left edge, (0,0)→(0,h). The right edge is this path translated by (w,0). */
  public List<Cubic> leftEdge(){
    return custom()?leftPath:Collections.singletonList(left());
  }
  /** Closed boundary: top, right (= left + w), bottom (= top + h, reversed), left reversed. */
  public List<Cubic> boundary(){
    List<Cubic> out=new ArrayList<>(),top=topEdge(),left=leftEdge();
    out.addAll(top);
    for(Cubic c:left)out.add(c.shift(offset(1,0)));
    for(int i=top.size()-1;i>=0;i--)out.add(top.get(i).shift(offset(0,1)).reverse());
    for(int i=left.size()-1;i>=0;i--)out.add(left.get(i).reverse());
    return out;
  }
  public V handle(int k){
    Cubic e=k<2?top():left();
    return k%2==0?e.b:e.c;
  }
  public Tile edit(int k,double normalMm){
    if(custom())throw new IllegalArgumentException("Custom edges: drag their nodes, or reset to simple edges first");
    double[] n=bend.clone();
    n[k]=Math.max(-.12,Math.min(.12,normalMm/Math.min(w,h)));
    return new Tile(w,h,cols,rows,n);
  }
  /** Replace both canonical edges with custom paths (corner ends fixed). */
  public Tile edges(List<Cubic> top,List<Cubic> left){
    return new Tile(w,h,cols,rows,bend,top,left);
  }
  /** Discard custom paths and return to the stored bend edges. */
  public Tile simpleEdges(){
    return new Tile(w,h,cols,rows,bend);
  }
  public Tile resize(double w,double h,int cols,int rows){
    if(!custom())return new Tile(w,h,cols,rows,bend);
    double sx=w/this.w,sy=h/this.h;
    return new Tile(w,h,cols,rows,bend,scale(topPath,sx,sy,new V(w,0)),scale(leftPath,sx,sy,new V(0,h)));
  }
  private static List<Cubic> scale(List<Cubic> e,double sx,double sy,V end){
    List<Cubic> out=new ArrayList<>();
    for(int i=0;i<e.size();i++){
      Cubic c=e.get(i);
      V a=i==0?new V(0,0):out.get(i-1).d,d=i==e.size()-1?end:new V(c.d.x*sx,c.d.y*sy);
      out.add(new Cubic(a,new V(c.b.x*sx,c.b.y*sy),new V(c.c.x*sx,c.c.y*sy),d));
    }
    return out;
  }
  public double x(){
    return -(cols/2)*w;
  }
  public double y(){
    return -(rows/2)*h;
  }
  public double width(){
    return cols*w;
  }
  public double height(){
    return rows*h;
  }
  public V cellOrigin(V p){
    return offset((long)Math.floor(p.x/w),(long)Math.floor(p.y/h));
  }
}
