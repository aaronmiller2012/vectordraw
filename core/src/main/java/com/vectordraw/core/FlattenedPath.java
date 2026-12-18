package com.vectordraw.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import static com.vectordraw.core.Document.*;
import static com.vectordraw.core.Geometry.*;

/**
 * Reads the flattened form of a native filled path into closed polyline contours.
 *
 * <p>Input is Android {@code Path.approximate()} output: (fraction, x, y) triples. A native close emits a line back
 * to the contour's start and then a zero-length point, so every closed contour ends on its own start point. A new
 * contour (a move) repeats the previous fraction with a jump in position. A move is only recognised after the
 * current contour has returned to its start; a very short real segment whose float fraction does not change is
 * therefore never mistaken for a move. Segment endpoints are exact; curved spans are approximated within the
 * caller's tolerance, so results are polylines, not refitted Béziers.
 */
public final class FlattenedPath {
    private FlattenedPath() {}

    /** Closed point loops in document coordinates (local float coordinates plus {@code origin}). */
    public static List<List<V>> loops(float[] data, V origin, double eps) {
        if (data == null || data.length % 3 != 0) throw new IllegalArgumentException("Invalid flattened path");
        if (!(eps >= 0) || !Double.isFinite(eps)) throw new IllegalArgumentException("Invalid tolerance");
        List<List<V>> out = new ArrayList<>();
        List<V> current = null;
        V start = null;
        float lastFraction = Float.NaN;
        for (int i = 0; i < data.length; i += 3) {
            float f = data[i], x = data[i + 1], y = data[i + 2];
            if (!Float.isFinite(f) || !Float.isFinite(x) || !Float.isFinite(y)) throw new IllegalArgumentException("Invalid native path coordinates");
            V p = new V(origin.x + x, origin.y + y);
            if (current == null) {
                current = new ArrayList<>();
                current.add(p);
                start = p;
                lastFraction = f;
                continue;
            }
            V previous = current.get(current.size() - 1);
            boolean sameFraction = f == lastFraction;
            lastFraction = f;
            if (sameFraction && p.distance(previous) <= eps) continue;
            if (sameFraction && current.size() > 1 && previous.distance(start) <= eps) {
                finish(current, out, eps);
                current = new ArrayList<>();
                current.add(p);
                start = p;
                continue;
            }
            if (p.distance(previous) > eps) current.add(p);
        }
        if (current != null) finish(current, out, eps);
        return out;
    }

    private static void finish(List<V> loop, List<List<V>> out, double eps) {
        if (loop.size() > 1 && loop.get(loop.size() - 1).distance(loop.get(0)) <= eps) loop.remove(loop.size() - 1);
        if (loop.size() >= 3) out.add(Collections.unmodifiableList(loop));
    }

    /** Closed straight-segment contours, bounded by the document's per-object limits. */
    public static List<Contour> contours(float[] data, V origin, int maxContours, int maxSegments) {
        List<List<V>> loops = loops(data, origin, 1e-9);
        if (loops.size() > maxContours) throw new IllegalArgumentException("Result has " + loops.size() + " contours; limit " + maxContours);
        List<Contour> out = new ArrayList<>();
        int segments = 0;
        for (List<V> loop : loops) {
            segments += loop.size();
            if (segments > maxSegments) throw new IllegalArgumentException("Flattened result exceeds " + maxSegments + " segments; simplify the artwork");
            List<Cubic> cs = new ArrayList<>();
            for (int k = 0; k < loop.size(); k++) cs.add(Cubic.line(loop.get(k), loop.get((k + 1) % loop.size())));
            out.add(new Contour(cs, true));
        }
        return out;
    }
}
