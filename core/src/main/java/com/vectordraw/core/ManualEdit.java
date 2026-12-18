package com.vectordraw.core;
import java.util.*;
import static com.vectordraw.core.Geometry.*;
import static com.vectordraw.core.Document.*;

/** Manual editing on the active layer. No raster masks or white-paint erasing. */
public final class ManualEdit {
    private ManualEdit(){}
    /** Repeat documents are edited in source coordinates; RepeatEdits maps touches through instance offsets. */
    private static Layer editable(Document d,int li){Layer l=d.layers.get(li);if(l.locked||!l.visible)throw new IllegalStateException("Select a visible, unlocked layer");return l;}
    /** Cubic-ray winding test; no fixed polygon sampling. */
    public static boolean contains(Shape s,V p){return CurveMath.contains(s,p);}
    /** Recolor a single closed object. Explicit fill can close a near-closed open path. */
    public static Document fill(Document d,int li,V p,int color,double closure){Layer l=editable(d,li);if(l.clip!=null&&!contains(l.clip,p))return d;for(int i=l.shapes.size()-1;i>=0;i--){Shape s=l.shapes.get(i);Bounds b=s.bounds();if(p.x<b.minX||p.x>b.maxX||p.y<b.minY||p.y>b.maxY)continue;if(!s.closed){if(closure<=0||s.curves.size()<3||s.curves.get(0).a.distance(s.curves.get(s.curves.size()-1).d)>closure)continue;s=new Shape(s.curves,true,s.stroke,s.fill,s.width);}if(contains(s,p))return d.shape(li,i,s.withFill(color));}return d;}
    private static final class Sweep {
        final List<V> points;final Bounds bounds=new Bounds();long work=0;
        Sweep(List<V> p){if(p.isEmpty()||p.size()>512)throw new IllegalArgumentException("Eraser gesture too long; lift and continue");points=p;for(V v:p)bounds.add(v);}
        double distance(V p){work+=points.size();if(work>8_000_000)throw new IllegalArgumentException("Eraser operation too complex; use a shorter gesture");double d=p.distance(points.get(0));for(int i=1;i<points.size();i++)d=Math.min(d,Geometry.segmentDistance(p,points.get(i-1),points.get(i)));return d;}
        boolean overlaps(Bounds b,double pad){return bounds.minX<=b.maxX+pad&&bounds.maxX>=b.minX-pad&&bounds.minY<=b.maxY+pad&&bounds.maxY>=b.minY-pad;}
    }
    private static Cubic[] half(Cubic c){V ab=c.a.lerp(c.b,.5),bc=c.b.lerp(c.c,.5),cd=c.c.lerp(c.d,.5),abc=ab.lerp(bc,.5),bcd=bc.lerp(cd,.5),m=abc.lerp(bcd,.5);return new Cubic[]{new Cubic(c.a,ab,abc,m),new Cubic(m,bcd,cd,c.d)};}
    private static double reach(Cubic c,V m){return Math.max(Math.max(m.distance(c.a),m.distance(c.b)),Math.max(m.distance(c.c),m.distance(c.d)));}
    // Distance to sweep is 1-Lipschitz. Convex hull bounds give conservative classification.
    private static boolean hit(Cubic c,Sweep sweep,double radius,double tol,int depth){V m=c.at(.5);double b=reach(c,m),d=sweep.distance(m);if(d-b>radius)return false;if(d<=radius||b<=tol||depth>=24)return true;Cubic[] h=half(c);return hit(h[0],sweep,radius,tol,depth+1)||hit(h[1],sweep,radius,tol,depth+1);}
    private static final class Pieces {final List<List<Cubic>> all=new ArrayList<>();List<Cubic> current;int count;boolean removed;void cut(){removed=true;current=null;}void keep(Cubic c){if(++count>MAX_SEGMENTS)throw new IllegalArgumentException("Too many eraser fragments");if(current==null){current=new ArrayList<>();all.add(current);}current.add(c);}}
    private static void clip(Cubic c,Sweep s,double r,double tol,int depth,Pieces p){V m=c.at(.5);double b=reach(c,m),d=s.distance(m);if(d-b>r){p.keep(c);return;}if(d+b<=r||b<=tol||depth>=24){p.cut();return;}Cubic[] h=half(c);clip(h[0],s,r,tol,depth+1,p);clip(h[1],s,r,tol,depth+1,p);}
    /** Segment eraser trims only open stroked paths; object eraser also deletes filled/closed paths. */
    public static Document erase(Document d,int li,List<V> points,double radius,double tolerance,boolean whole){Layer l=editable(d,li);if(!Double.isFinite(radius)||radius<=0||!Double.isFinite(tolerance)||tolerance<=0)throw new IllegalArgumentException("Invalid eraser size");Sweep sw=new Sweep(points);List<Shape> out=new ArrayList<>();boolean changed=false;for(Shape s:l.shapes){double r=radius+((s.stroke>>>24)!=0?s.width/2:0);if(!sw.overlaps(s.bounds(),r)){out.add(s);continue;}if(whole){boolean h=false;if(s.closed&&(s.gradient!=null||(s.fill>>>24)!=0)){for(V p:points)if(contains(s,p)){h=true;break;}}if(!h)for(Cubic c:s.edges())if(hit(c,sw,r,tolerance,0)){h=true;break;}if(h)changed=true;else out.add(s);continue;}if(s.closed||(s.stroke>>>24)==0){out.add(s);continue;}Pieces q=new Pieces();for(Cubic c:s.curves)clip(c,sw,r,tolerance,0,q);if(!q.removed){out.add(s);continue;}changed=true;for(List<Cubic> cs:q.all)if(!cs.isEmpty())out.add(new Shape(cs,false,s.stroke,0,s.width));}return changed?d.layer(li,l.shapes(out)):d;}
}
