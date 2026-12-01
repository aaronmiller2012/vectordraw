package com.vectordraw.core;

import java.util.BitSet;
import java.util.List;
import static com.vectordraw.core.Document.Shape;
import static com.vectordraw.core.Geometry.Bounds;

/** Immutable, paint-order-preserving bounding hierarchy for a manual layer.
 * Control hulls conservatively contain cubic curves, including round stroke joins/caps.
 * Adjacent paint-order ranges are grouped; construction is O(n) with bounded depth.
 * Repeated tiles use their existing offset enumeration instead of this index.
 */
public final class ViewportIndex {
    private final Node root;
    private static final class Node {
        final int from,to;
        final double left,top,right,bottom;
        final Node a,b;
        Node(List<Shape> shapes,int from,int to){
            this.from=from;this.to=to;
            if(to-from==1){
                Shape shape=shapes.get(from);Bounds extent=shape.bounds();double pad=shape.width/2;
                left=extent.minX-pad;top=extent.minY-pad;right=extent.maxX+pad;bottom=extent.maxY+pad;a=b=null;
            }else{
                int mid=from+(to-from)/2;a=new Node(shapes,from,mid);b=new Node(shapes,mid,to);
                left=Math.min(a.left,b.left);top=Math.min(a.top,b.top);right=Math.max(a.right,b.right);bottom=Math.max(a.bottom,b.bottom);
            }
        }
        void query(double l,double t,double r,double bot,BitSet out){
            if(right<l||bottom<t||left>r||top>bot)return;
            if(l<=left&&t<=top&&r>=right&&bot>=bottom){out.set(from,to);return;}
            if(a==null){out.set(from);return;}
            a.query(l,t,r,bot,out);b.query(l,t,r,bot,out);
        }
    }
    public ViewportIndex(List<Shape> shapes){root=shapes.isEmpty()?null:new Node(shapes,0,shapes.size());}
    /** Inclusive intersections; returned indices always refer to original paint order. */
    public BitSet query(double left,double top,double right,double bottom){
        if(!Double.isFinite(left)||!Double.isFinite(top)||!Double.isFinite(right)||!Double.isFinite(bottom)||left>right||top>bottom)throw new IllegalArgumentException("Invalid viewport");
        BitSet result=new BitSet();if(root!=null)root.query(left,top,right,bottom,result);return result;
    }
}
