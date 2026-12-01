package com.vectordraw.core;

import java.util.*;
import static com.vectordraw.core.Geometry.*;
import static com.vectordraw.core.Document.*;

/** Screen-space callers supply a document-space radius; never quantize model coordinates. */
public final class PointPicking {
    private PointPicking() {}
    public static V nearest(V p, Iterable<V> points, double radius) {
        if (!Double.isFinite(radius) || radius < 0) throw new IllegalArgumentException("Invalid pick radius");
        V best = null; double distance = radius;
        for (V q : points) { double d = p.distance(q); if (d <= distance && (best == null || d < distance)) { best = q; distance = d; } }
        return best;
    }
    public static V anchors(V p, List<Shape> shapes, double radius) {
        V best = null; double distance = radius;
        for (Shape s : shapes) for (Contour t:s.contours) for (Cubic c : t.curves) {
            double d = p.distance(c.a); if (d <= distance && (best == null || d < distance)) { best = c.a; distance = d; }
            d = p.distance(c.d); if (d <= distance && (best == null || d < distance)) { best = c.d; distance = d; }
        }
        return best;
    }
    /** Immutable session: captures the source document and layer, and accepts four points. */
    public static final class Alignment {
        public final Document base; public final int layer; public final List<V> points;
        public Alignment(Document d, int layer) { this(d, layer, Collections.emptyList()); Layer l=d.layers.get(layer); if(d.repeat||l.locked||!l.visible||l.shapes.isEmpty())throw new IllegalArgumentException("Select a visible, editable drawing layer"); }
        private Alignment(Document d,int layer,List<V> points){base=d;this.layer=layer;this.points=Collections.unmodifiableList(points);}
        public boolean valid(Document d,int active){return d==base&&active==layer;}
        public Alignment add(V p){if(points.size()==4)throw new IllegalStateException("Alignment complete");if(points.size()%2==1&&points.get(points.size()-1).distance(p)<1e-8)throw new IllegalArgumentException("Choose distinct points");List<V> q=new ArrayList<>(points);q.add(Objects.requireNonNull(p));return new Alignment(base,layer,q);}
        public Construction.Transform transform(boolean resize){if(points.size()!=4)throw new IllegalStateException("Choose four points");return Construction.align(points.get(0),points.get(1),points.get(2),points.get(3),resize);}
    }
}
