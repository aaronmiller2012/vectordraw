package com.vectordraw.core;
import java.util.*;
import static com.vectordraw.core.Geometry.*;

/** Rectangular p1 tile. Two canonical edges; paired edges are derived, never persisted. */
public final class Tile {
    public final double w,h; public final int cols,rows; private final double[] bend;
    public Tile(double w,double h,int cols,int rows,double... bend){
        if(!Double.isFinite(w)||!Double.isFinite(h)||w<1||h<1||w>1000||h>1000||cols<1||cols>12||rows<1||rows>12||bend.length!=4)throw new IllegalArgumentException("Tile dimensions out of range");
        this.w=w;this.h=h;this.cols=cols;this.rows=rows;this.bend=bend.clone();for(double b:bend)if(!Double.isFinite(b)||Math.abs(b)>.12)throw new IllegalArgumentException("Edge bend exceeds safe range");
    }
    public static Tile sample(){return new Tile(40,40,3,3,.10,-.08,-.08,.10);}
    public double bend(int k){return bend[k];} public double limit(){return .12*Math.min(w,h);}
    public V offset(long i,long j){return new V(i*w,j*h);}
    public Cubic top(){double s=Math.min(w,h);return new Cubic(new V(0,0),new V(w/3,bend[0]*s),new V(2*w/3,bend[1]*s),new V(w,0));}
    public Cubic left(){double s=Math.min(w,h);return new Cubic(new V(0,0),new V(bend[2]*s,h/3),new V(bend[3]*s,2*h/3),new V(0,h));}
    public List<Cubic> boundary(){return Arrays.asList(top(),left().shift(offset(1,0)),top().shift(offset(0,1)).reverse(),left().reverse());}
    public V handle(int k){Cubic e=k<2?top():left();return k%2==0?e.b:e.c;}
    public Tile edit(int k,double normalMm){double[] n=bend.clone();n[k]=Math.max(-.12,Math.min(.12,normalMm/Math.min(w,h)));return new Tile(w,h,cols,rows,n);}
    public Tile resize(double w,double h,int cols,int rows){return new Tile(w,h,cols,rows,bend);}
    public double x(){return -(cols/2)*w;} public double y(){return -(rows/2)*h;} public double width(){return cols*w;} public double height(){return rows*h;}
    public V cellOrigin(V p){return offset((long)Math.floor(p.x/w),(long)Math.floor(p.y/h));}
}
