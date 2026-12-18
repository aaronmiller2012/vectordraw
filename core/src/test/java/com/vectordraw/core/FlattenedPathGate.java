package com.vectordraw.core;

import java.util.*;
import static com.vectordraw.core.Document.*;
import static com.vectordraw.core.Geometry.*;

/** Regression gate for reading native shape-operation results on Android 13 and older (Path.approximate output). */
public final class FlattenedPathGate {
    private static int checks;
    private static void ok(boolean b, String what) { checks++; if (!b) throw new AssertionError("FlattenedPath: " + what); }

    /** Emulates Skia's approximate(): move = repeated length, close = line to start plus a zero-length point. */
    private static final class Emitter {
        final List<Float> data = new ArrayList<>();
        float length = 0, lx, ly;
        void move(float x, float y) { add(x, y); }
        void line(float x, float y) { length += (float) Math.hypot(x - lx, y - ly); add(x, y); }
        void closeTo(float x, float y) { line(x, y); line(x, y); }
        private void add(float x, float y) { data.add(length); data.add(x); data.add(y); lx = x; ly = y; }
        float[] array() {
            float[] out = new float[data.size()];
            for (int i = 0; i < out.length; i++) out[i] = data.get(i);
            for (int i = 0; i < out.length; i += 3) out[i] = length == 0 ? 0 : out[i] / length;
            return out;
        }
    }

    private static double area(List<V> q) {
        double a = 0;
        for (int i = 0; i < q.size(); i++) { V p = q.get(i), r = q.get((i + 1) % q.size()); a += p.x * r.y - r.x * p.y; }
        return a / 2;
    }

    private static void square(Emitter e, float x, float y, float s, boolean ccw) {
        e.move(x, y);
        if (ccw) { e.line(x + s, y); e.line(x + s, y + s); e.line(x, y + s); }
        else { e.line(x, y + s); e.line(x + s, y + s); e.line(x + s, y); }
        e.closeTo(x, y);
    }

    public static void main(String[] args) {
        V o = new V(100, -50);
        // Two disjoint squares become two closed contours with exact corners.
        Emitter e = new Emitter();
        square(e, 0, 0, 10, true);
        square(e, 20, 0, 5, true);
        List<List<V>> loops = FlattenedPath.loops(e.array(), o, 1e-9);
        ok(loops.size() == 2, "two contours");
        ok(loops.get(0).size() == 4 && loops.get(1).size() == 4, "four exact corners each");
        ok(loops.get(0).get(0).distance(new V(100, -50)) == 0 && loops.get(1).get(2).distance(new V(125, -45)) == 0, "origin applied exactly");
        ok(Math.abs(area(loops.get(0)) - 100) < 1e-9 && Math.abs(area(loops.get(1)) - 25) < 1e-9, "areas");

        // A hole keeps its own contour and opposite winding (subtract result).
        e = new Emitter();
        square(e, 0, 0, 10, true);
        square(e, 3, 3, 4, false);
        List<Contour> holed = FlattenedPath.contours(e.array(), o, 128, MAX_SEGMENTS);
        ok(holed.size() == 2 && holed.get(0).closed && holed.get(1).closed, "outer and hole");
        Shape s = new Shape(holed, FillRule.NON_ZERO, 0, 0xff000000, .1);
        ok(s.closed, "result shape closed");
        ok(holed.get(0).curves.size() == 4 && holed.get(1).curves.size() == 4, "line segment count");

        // A very short real segment that does not change the float fraction must not split the contour.
        float[] tiny = {0f, 0, 0, .25f, 10, 0, .25f, 10, 1e-6f, .5f, 10, 10, .75f, 0, 10, 1f, 0, 0, 1f, 0, 0};
        loops = FlattenedPath.loops(tiny, new V(0, 0), 1e-9);
        ok(loops.size() == 1 && loops.get(0).size() == 5, "tiny segment kept inside one contour");

        // Moves are only accepted once the open contour has returned to its start.
        float[] move = {0f, 0, 0, .3f, 4, 0, .3f, 9, 9, .6f, 9, 12, 1f, 0, 0};
        loops = FlattenedPath.loops(move, new V(0, 0), 1e-9);
        ok(loops.size() == 1, "jump before closure is not a contour break");

        // A flattened circle keeps its area within the flattening tolerance.
        e = new Emitter();
        int n = 720; double r = 25;
        e.move((float) r, 0);
        for (int k = 1; k < n; k++) e.line((float) (r * Math.cos(2 * Math.PI * k / n)), (float) (r * Math.sin(2 * Math.PI * k / n)));
        e.closeTo((float) r, 0);
        loops = FlattenedPath.loops(e.array(), new V(0, 0), 1e-9);
        ok(loops.size() == 1 && loops.get(0).size() == n, "circle points");
        ok(Math.abs(area(loops.get(0)) - Math.PI * r * r) < .05, "circle area");

        // Degenerate and malformed input.
        ok(FlattenedPath.loops(new float[0], o, 1e-9).isEmpty(), "empty path");
        ok(FlattenedPath.loops(new float[]{0, 1, 1, 0, 2, 2}, o, 1e-9).isEmpty(), "two-point contour dropped");
        reject(() -> FlattenedPath.loops(new float[]{0, 1}, o, 1e-9));
        reject(() -> FlattenedPath.loops(new float[]{0, Float.NaN, 1}, o, 1e-9));
        e = new Emitter();
        for (int k = 0; k < 3; k++) square(e, 20 * k, 0, 5, true);
        float[] three = e.array();
        reject(() -> FlattenedPath.contours(three, o, 2, MAX_SEGMENTS));
        reject(() -> FlattenedPath.contours(three, o, 128, 8));
        System.out.println("PASS FlattenedPathGate: " + checks + " checks (contour breaks, exact corners, holes, tiny segments, limits)");
    }

    private static void reject(Runnable r) {
        try { r.run(); } catch (IllegalArgumentException expected) { checks++; return; }
        throw new AssertionError("FlattenedPath accepted invalid input");
    }
}
