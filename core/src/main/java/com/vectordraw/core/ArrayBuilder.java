package com.vectordraw.core;

import java.util.*;
import static com.vectordraw.core.Document.*;
import static com.vectordraw.core.Geometry.*;

/**
 * Step-and-repeat and radial ring arrays of selected whole objects, each built as one document revision (one undo step).
 * Members are {layer, shape} pairs and may span layers; copies are appended to their own member's layer, copy by copy, so
 * each copy keeps the selection's internal paint order and later copies paint above earlier ones. Stroke width stays fixed,
 * as in {@link ObjectEditing#transform}.
 */
public final class ArrayBuilder {
    public static final int MAX_COPIES = 100;
    private static final V ZERO = new V(0, 0);

    private ArrayBuilder() {}

    /** The members and the copies, ready to become the selection; pairs are {layer, shape}. */
    public static final class Result {
        public final Document document;
        public final List<int[]> members;
        Result(Document document, List<int[]> members) {
            this.document = document;
            this.members = Collections.unmodifiableList(members);
        }
    }

    /** Copy k (1..copies) maps p to rotate(pivot, k·stepDegrees)(pivot + (p − pivot)·stepScale^k) + k·stepShift. */
    public static Document linear(Document doc, int li, List<Integer> shapeIndices, int copies, V pivot, V stepShift, double stepDegrees, double stepScale) {
        return linear(doc, members(li, shapeIndices), copies, pivot, stepShift, stepDegrees, stepScale).document;
    }

    public static Result linear(Document doc, List<int[]> members, int copies, V pivot, V stepShift, double stepDegrees, double stepScale) {
        if (copies < 1 || copies > MAX_COPIES) throw new IllegalArgumentException("Copies must be 1–" + MAX_COPIES);
        if (!Double.isFinite(stepScale) || stepScale < 0.1 || stepScale > 10) throw new IllegalArgumentException("Step scale must be 10%–1000%");
        if (!Double.isFinite(stepDegrees)) throw new IllegalArgumentException("Invalid step angle");
        Objects.requireNonNull(pivot);
        Objects.requireNonNull(stepShift);
        List<Step> steps = new ArrayList<>();
        for (int k = 1; k <= copies; k++) {
            double factor = Math.pow(stepScale, k);
            if (!(factor >= 1e-6 && factor <= 1e6)) throw new IllegalArgumentException("Step scale grows too far over " + copies + " copies");
            steps.add(new Step(pivot, stepDegrees * k, factor, stepShift.mul(k)));
        }
        return build(doc, members, steps);
    }

    /** totalCount items evenly around pivot, the original included; copy k sits at k·360°/totalCount. */
    public static Document radial(Document doc, int li, List<Integer> shapeIndices, int totalCount, V pivot, boolean rotateItems) {
        return radial(doc, members(li, shapeIndices), totalCount, pivot, rotateItems).document;
    }

    /**
     * With rotateItems each copy turns with the ring. Without it each member keeps its orientation and its bounds centre moves
     * to the rotated position of that centre.
     */
    public static Result radial(Document doc, List<int[]> members, int totalCount, V pivot, boolean rotateItems) {
        if (totalCount < 2 || totalCount > MAX_COPIES) throw new IllegalArgumentException("Total items must be 2–" + MAX_COPIES);
        Objects.requireNonNull(pivot);
        double step = 360.0 / totalCount;
        List<Step> steps = new ArrayList<>();
        for (int k = 1; k < totalCount; k++) steps.add(new Step(pivot, step * k, 1, ZERO).turning(rotateItems));
        return build(doc, members, steps);
    }

    private static final class Step {
        final V pivot, shift;
        final double degrees, factor;
        final boolean turn;
        Step(V pivot, double degrees, double factor, V shift) { this(pivot, degrees, factor, shift, true); }
        private Step(V pivot, double degrees, double factor, V shift, boolean turn) {
            this.pivot = pivot; this.degrees = degrees; this.factor = factor; this.shift = shift; this.turn = turn;
        }
        Step turning(boolean t) { return new Step(pivot, degrees, factor, shift, t); }
        Shape apply(Shape s) {
            if (!turn) {
                Bounds b = s.bounds();
                V center = new V((b.minX + b.maxX) / 2, (b.minY + b.maxY) / 2);
                return s.shift(Outline.transform(center, pivot, degrees, ZERO).sub(center));
            }
            if (factor == 1) return Outline.transform(s, pivot, degrees, shift);
            return s.map(c -> new Cubic(ObjectEditing.map(c.a, pivot, degrees, factor, shift), ObjectEditing.map(c.b, pivot, degrees, factor, shift),
                ObjectEditing.map(c.c, pivot, degrees, factor, shift), ObjectEditing.map(c.d, pivot, degrees, factor, shift)), s.width);
        }
    }

    private static List<int[]> members(int li, List<Integer> shapeIndices) {
        List<int[]> m = new ArrayList<>();
        for (int si : shapeIndices) m.add(new int[]{li, si});
        return m;
    }

    private static Result build(Document doc, List<int[]> members, List<Step> steps) {
        if (members.isEmpty()) throw new IllegalArgumentException("Select at least one object");
        List<int[]> sorted = new ArrayList<>();
        for (int[] m : members) {
            if (m[0] < 0 || m[0] >= doc.layers.size()) throw new IllegalArgumentException("Selection expired");
            Layer l = doc.layers.get(m[0]);
            String blocked = ToolSettings.blocked(l, true);
            if (blocked != null) throw new IllegalStateException(blocked);
            if (m[1] < 0 || m[1] >= l.shapes.size()) throw new IllegalArgumentException("Selection expired");
            for (int[] o : sorted) if (o[0] == m[0] && o[1] == m[1]) throw new IllegalArgumentException("Duplicate selection");
            sorted.add(new int[]{m[0], m[1]});
        }
        sorted.sort(Comparator.<int[]>comparingInt(a -> a[0]).thenComparingInt(a -> a[1]));
        long total = (long) sorted.size() * steps.size();
        if (total > Document.MAX_OBJECTS) throw new IllegalArgumentException("Array would add " + total + " objects; the limit for one edit is " + Document.MAX_OBJECTS);
        Map<Integer, List<Shape>> layers = new TreeMap<>();
        List<int[]> result = new ArrayList<>(sorted);
        for (int[] m : sorted) layers.computeIfAbsent(m[0], k -> new ArrayList<>(doc.layers.get(k).shapes));
        for (Step t : steps) for (int[] m : sorted) {
            List<Shape> q = layers.get(m[0]);
            q.add(t.apply(doc.layers.get(m[0]).shapes.get(m[1])));
            result.add(new int[]{m[0], q.size() - 1});
        }
        List<Layer> next = new ArrayList<>(doc.layers);
        for (Map.Entry<Integer, List<Shape>> e : layers.entrySet()) next.set(e.getKey(), next.get(e.getKey()).shapes(e.getValue()));
        return new Result(doc.layers(next), result);
    }
}
