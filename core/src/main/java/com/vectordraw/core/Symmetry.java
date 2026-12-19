package com.vectordraw.core;

import java.util.*;
import static com.vectordraw.core.Document.*;
import static com.vectordraw.core.Geometry.*;

/**
 * Rotational and kaleidoscope symmetry around a movable document pivot. Session drawing state, not document content:
 * a committed stroke is expanded into ordinary independent objects in one document revision (one undo step).
 *
 * <p>Rotation gives the cyclic group of {@code axes} copies. With {@code mirror}, each rotated copy also gets its
 * reflection across the axis at the same angle; that reflection equals the rotation of the base copy's reflection
 * across the 0° axis, so the copies form the dihedral group and mirror lines lie every {@code 180/axes} degrees.
 */
public final class Symmetry {
    public static final int MIN_AXES = 2, MAX_AXES = 24;
    private static final V ZERO = new V(0, 0);
    public final boolean enabled;
    public final int axes;
    public final boolean mirror;
    public final V pivot;

    public Symmetry(boolean enabled, int axes, boolean mirror, V pivot) {
        if (axes < MIN_AXES || axes > MAX_AXES) throw new IllegalArgumentException("Symmetry axes must be 2–24");
        this.enabled = enabled;
        this.axes = axes;
        this.mirror = mirror;
        this.pivot = Objects.requireNonNull(pivot);
    }

    public static Symmetry off(V pivot) { return new Symmetry(false, 6, true, pivot); }
    public Symmetry withEnabled(boolean on) { return new Symmetry(on, axes, mirror, pivot); }
    public Symmetry withAxes(int n) { return new Symmetry(enabled, n, mirror, pivot); }
    public Symmetry withMirror(boolean m) { return new Symmetry(enabled, axes, m, pivot); }
    public Symmetry withPivot(V p) { return new Symmetry(enabled, axes, mirror, p); }

    /** Number of copies a stroke becomes, before coincident copies are dropped. */
    public int copies() { return enabled ? (mirror ? 2 * axes : axes) : 1; }

    /** Angles in degrees of the guide rays to draw from the pivot: sector edges, plus the mirror lines between them. */
    public double[] guideAngles() {
        int n = mirror ? 2 * axes : axes;
        double[] out = new double[n];
        for (int i = 0; i < n; i++) out[i] = i * 360.0 / n;
        return out;
    }

    /** Reflection of p across the line through pivot at the given angle (degrees). */
    public static V reflect(V p, V pivot, double degrees) {
        double a = Math.toRadians(degrees);
        double dx = Math.cos(a), dy = Math.sin(a);
        double vx = p.x - pivot.x, vy = p.y - pivot.y;
        double dot = vx * dx + vy * dy;
        return new V(pivot.x + 2 * dot * dx - vx, pivot.y + 2 * dot * dy - vy);
    }

    public static Cubic reflect(Cubic c, V pivot, double degrees) {
        return new Cubic(reflect(c.a, pivot, degrees), reflect(c.b, pivot, degrees), reflect(c.c, pivot, degrees), reflect(c.d, pivot, degrees));
    }

    public static Shape reflect(Shape s, V pivot, double degrees) {
        return s.map(c -> reflect(c, pivot, degrees), s.width);
    }

    /** The base shape first, then every symmetric copy; copies that coincide exactly with an earlier one are dropped. */
    public List<Shape> expand(Shape base) {
        if (base == null) return Collections.emptyList();
        if (!enabled) return Collections.singletonList(base);
        List<Shape> out = new ArrayList<>(copies());
        double step = 360.0 / axes;
        for (int i = 0; i < axes; i++) {
            double angle = i * step;
            Shape rotated = i == 0 ? base : Outline.transform(base, pivot, angle, ZERO);
            addDistinct(out, rotated);
            if (mirror) addDistinct(out, reflect(rotated, pivot, angle));
        }
        return out;
    }

    /** Eraser sweeps (polylines) in every symmetric position, base sweep first. */
    public List<List<V>> expandSweep(List<V> sweep) {
        if (!enabled || sweep.isEmpty()) return Collections.singletonList(sweep);
        List<List<V>> out = new ArrayList<>(copies());
        double step = 360.0 / axes;
        for (int i = 0; i < axes; i++) {
            double angle = i * step;
            List<V> rot = new ArrayList<>(sweep.size());
            List<V> mir = mirror ? new ArrayList<>(sweep.size()) : null;
            for (V p : sweep) {
                V rp = i == 0 ? p : Outline.transform(p, pivot, angle, ZERO);
                rot.add(rp);
                if (mir != null) mir.add(reflect(rp, pivot, angle));
            }
            out.add(rot);
            if (mir != null) out.add(mir);
        }
        return out;
    }

    /** Appends every copy of base to layer li in one revision. Layer and document limits apply to the whole set. */
    public Document commit(Document doc, int li, Shape base) {
        if (base == null) return doc;
        Layer l = doc.layers.get(li);
        if (l.locked || !l.visible) throw new IllegalStateException("Layer unavailable");
        List<Shape> q = new ArrayList<>(l.shapes);
        q.addAll(expand(base));
        return doc.layer(li, l.shapes(q));
    }

    private static void addDistinct(List<Shape> out, Shape s) {
        for (Shape t : out) if (same(t, s)) return;
        out.add(s);
    }

    /** Exact coincidence (1e-9 mm) of every control point in the same order: e.g. a stroke lying on a mirror line. */
    static boolean same(Shape a, Shape b) {
        if (a.contours.size() != b.contours.size() || a.segmentCount != b.segmentCount) return false;
        Bounds x = a.bounds(), y = b.bounds();
        if (Math.abs(x.minX - y.minX) > 1e-9 || Math.abs(x.minY - y.minY) > 1e-9 || Math.abs(x.maxX - y.maxX) > 1e-9 || Math.abs(x.maxY - y.maxY) > 1e-9) return false;
        for (int k = 0; k < a.contours.size(); k++) {
            List<Cubic> p = a.contours.get(k).curves, q = b.contours.get(k).curves;
            if (p.size() != q.size()) return false;
            for (int i = 0; i < p.size(); i++) {
                Cubic c = p.get(i), d = q.get(i);
                if (c.a.distance(d.a) > 1e-9 || c.b.distance(d.b) > 1e-9 || c.c.distance(d.c) > 1e-9 || c.d.distance(d.d) > 1e-9) return false;
            }
        }
        return true;
    }
}
