package com.vectordraw.app;
import android.annotation.TargetApi;
import java.util.*;
import com.vectordraw.core.*;
import static com.vectordraw.core.Document.*;
import static com.vectordraw.core.Geometry.*;

/** Filled-only edits. All native results are staged before document replacement. */
@TargetApi(34)
final class NativeEditing {
    private NativeEditing(){}
    private static List<Shape> op(Shape a,Shape b,PathEditing.Operation op){return AndroidPathfinder.apply(a,b,op,a.fill);}
    static Document erase(Document d,int li,List<V> points,double radius){Layer l=PathEditing.editable(d,li);List<Shape> masks=PrecisionEdit.sweep(points,radius),out=new ArrayList<>();boolean changed=false;int work=0;for(Shape s:l.shapes){if(s.gradient!=null||s.text!=null||!s.closed||(s.fill>>>24)==0||(s.stroke>>>24)!=0){out.add(s);continue;}List<Shape> cur=Collections.singletonList(s);for(Shape mask:masks){if(cur.isEmpty())break;Shape a=cur.get(0);if(!PrecisionEdit.overlap(a.bounds(),mask.bounds(),0))continue;if(++work>512)throw new IllegalArgumentException("Eraser complexity limit; use a shorter gesture");cur=op(a,mask,PathEditing.Operation.SUBTRACT);changed=true;}out.addAll(cur);}return changed?d.layer(li,l.shapes(out)):d;}
    static List<Shape> split(Shape s,V a,V b){Shape[] half=PrecisionEdit.knife(s,a,b);List<Shape> left=op(s,half[0],PathEditing.Operation.INTERSECT),right=op(s,half[1],PathEditing.Operation.INTERSECT);if(left.isEmpty()||right.isEmpty())throw new IllegalArgumentException("Knife must divide the filled area into two sides");List<Shape> out=new ArrayList<>(left);out.addAll(right);return out;}
    static Document knife(Document d,int li,int si,V a,V b){Layer l=PathEditing.editable(d,li);List<Shape> q=new ArrayList<>(l.shapes);List<Shape> parts=split(q.get(si),a,b);q.remove(si);q.addAll(si,parts);return d.layer(li,l.shapes(q));}
    static List<Shape> offset(Shape s,double distance){PrecisionEdit.filled(s);if(!Double.isFinite(distance)||Math.abs(distance)<.01||Math.abs(distance)>100)throw new IllegalArgumentException("Offset magnitude 0.01–100 mm");List<Shape> cur=op(s,s,PathEditing.Operation.UNITE);if(cur.isEmpty())return cur;List<List<V>> paths=PrecisionEdit.flatten(cur.get(0),Math.min(PrecisionEdit.FLATNESS,Math.abs(distance)/10));int count=0;for(List<V> q:paths)for(int i=1;i<q.size();i++){if(q.get(i-1).distance(q.get(i))<1e-10)continue;if(++count>256)throw new IllegalArgumentException("Offset complexity limit (256 flattened edges)");if(cur.isEmpty())return cur;cur=op(cur.get(0),PrecisionEdit.capsule(q.get(i-1),q.get(i),Math.abs(distance)),distance>0?PathEditing.Operation.UNITE:PathEditing.Operation.SUBTRACT);}return cur;}
    static Document offset(Document d,int li,int si,double dist,boolean copy){Layer l=PathEditing.editable(d,li);List<Shape> q=new ArrayList<>(l.shapes);List<Shape> result=offset(q.get(si),dist);if(result.isEmpty())throw new IllegalArgumentException("Offset would remove the entire shape");if(!copy)q.remove(si);q.addAll(si+(copy?1:0),result);return d.layer(li,l.shapes(q));}
}
