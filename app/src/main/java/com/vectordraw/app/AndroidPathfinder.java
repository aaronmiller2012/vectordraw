package com.vectordraw.app;

import android.annotation.TargetApi;
import android.graphics.Path;
import android.graphics.PathIterator;
import java.util.*;
import com.vectordraw.core.PathEditing;
import com.vectordraw.core.RichStyle;
import static com.vectordraw.core.Document.*;
import static com.vectordraw.core.Geometry.*;

/** Skia PathOps bridge; local origin reduces float loss. No rasterization. API 34+ reads exact curves; API 29–33 reads straight segments. */
@TargetApi(34)
final class AndroidPathfinder {
    /** Android 13 and older have no PathIterator; results are read back flattened within this tolerance. */
    static final float LEGACY_TOLERANCE_MM=.005f;
    private AndroidPathfinder(){}
    static List<Shape> apply(Shape a,Shape b,PathEditing.Operation op,int fill){
        a=com.vectordraw.core.TopologySafety.sanitize(a);b=com.vectordraw.core.TopologySafety.sanitize(b);if(!a.closed||!b.closed)throw new IllegalArgumentException("Pathfinder requires closed paths");Bounds x=a.bounds(),y=b.bounds();V origin=new V(Math.min(x.minX,y.minX),Math.min(x.minY,y.minY));
        if(Math.max(Math.max(x.maxX,y.maxX)-origin.x,Math.max(x.maxY,y.maxY)-origin.y)>5000)throw new IllegalArgumentException("Pathfinder extent exceeds 5,000 mm");
        com.vectordraw.core.TopologySafety.requireDistinctFloatPoints(a,b,origin);
        Path p=path(a,origin),q=path(b,origin);List<Shape> out=new ArrayList<>();
        switch(op){
            case UNITE:out.addAll(run(p,q,Path.Op.UNION,origin,a,fill));break;
            case SUBTRACT:out.addAll(run(p,q,Path.Op.DIFFERENCE,origin,a,fill));break;
            case INTERSECT:out.addAll(run(p,q,Path.Op.INTERSECT,origin,a,fill));break;
            case EXCLUDE:out.addAll(run(p,q,Path.Op.XOR,origin,a,fill));break;
            case DIVIDE:
                out.addAll(run(p,q,Path.Op.DIFFERENCE,origin,a,fill));
                out.addAll(run(p,q,Path.Op.INTERSECT,origin,a,fill));
                out.addAll(run(q,p,Path.Op.DIFFERENCE,origin,a,fill));break;
            default:throw new IllegalArgumentException("Unknown operation");
        }
        return out;
    }
    private static float coord(double v){float f=(float)v;if(!Double.isFinite(v)||!Float.isFinite(f)||Math.abs(f-v)>.001)throw new IllegalArgumentException("Input exceeds Pathfinder float precision");return f;}
    private static Path path(Shape s,V o){Path p=new Path();p.setFillType(s.fillRule==FillRule.EVEN_ODD?Path.FillType.EVEN_ODD:Path.FillType.WINDING);for(Contour t:s.contours){V a=t.curves.get(0).a;p.moveTo(coord(a.x-o.x),coord(a.y-o.y));for(Cubic c:t.curves)p.cubicTo(coord(c.b.x-o.x),coord(c.b.y-o.y),coord(c.c.x-o.x),coord(c.c.y-o.y),coord(c.d.x-o.x),coord(c.d.y-o.y));p.close();}return p;}
    private static V point(float[] p,int i,V o){if(p==null||i<0||i>=p.length-1||!Float.isFinite(p[i])||!Float.isFinite(p[i+1]))throw new IllegalArgumentException("Invalid native path coordinates");return new V(o.x+p[i],o.y+p[i+1]);}
    private static List<Shape> run(Path a,Path b,Path.Op op,V o,Shape style,int fill){Path result=new Path();if(!result.op(a,b,op))throw new IllegalArgumentException("Pathfinder could not resolve these contours");if(result.isInverseFillType())throw new IllegalArgumentException("Inverse fill unsupported");if(android.os.Build.VERSION.SDK_INT<34){List<Contour> flat=com.vectordraw.core.FlattenedPath.contours(result.approximate(LEGACY_TOLERANCE_MM),o,128,MAX_SEGMENTS);return flat.isEmpty()?Collections.emptyList():Collections.singletonList(new Shape(flat,result.getFillType()==Path.FillType.EVEN_ODD?FillRule.EVEN_ODD:FillRule.NON_ZERO,style.stroke,fill,style.width));}List<Contour> out=new ArrayList<>();List<Cubic> cs=null;V last=null;int count=0;PathIterator it=result.getPathIterator();while(it.hasNext()){
            PathIterator.Segment seg=it.next();int verb=seg.getVerb();float[] p=seg.getPoints();
            if(verb==PathIterator.VERB_MOVE){if(cs!=null&&!cs.isEmpty())throw new IllegalArgumentException("Unclosed result contour");cs=new ArrayList<>();last=point(p,0,o);continue;}
            if(verb==PathIterator.VERB_CLOSE){if(cs!=null&&!cs.isEmpty()){if(out.size()>=128)throw new IllegalArgumentException("Pathfinder contour limit");out.add(new Contour(cs,true));}cs=null;last=null;continue;}
            if(verb==PathIterator.VERB_DONE)break;if(cs==null||last==null||++count>MAX_SEGMENTS)throw new IllegalArgumentException("Invalid or oversized Pathfinder result");
            V start=point(p,0,o);if(start.distance(last)>1e-8)throw new IllegalArgumentException("Disconnected Pathfinder output");
            Cubic c;if(verb==PathIterator.VERB_LINE)c=Cubic.line(last,point(p,2,o));else if(verb==PathIterator.VERB_QUAD){V k=point(p,2,o),end=point(p,4,o);c=new Cubic(last,last.lerp(k,2.0/3),end.lerp(k,2.0/3),end);}else if(verb==PathIterator.VERB_CUBIC)c=new Cubic(last,point(p,2,o),point(p,4,o),point(p,6,o));else throw new IllegalArgumentException("Unsupported conic or unknown result; original artwork retained");cs.add(c);last=c.d;
        }
        if(cs!=null&&!cs.isEmpty())throw new IllegalArgumentException("Unclosed result contour");return out.isEmpty()?Collections.emptyList():Collections.singletonList(new Shape(out,result.getFillType()==Path.FillType.EVEN_ODD?FillRule.EVEN_ODD:FillRule.NON_ZERO,style.stroke,fill,style.width));
    }
}
