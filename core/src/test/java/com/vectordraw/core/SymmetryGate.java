package com.vectordraw.core;

import java.util.*;
import static com.vectordraw.core.Document.*;
import static com.vectordraw.core.Geometry.*;

/** Build 039: rotational/kaleidoscope symmetry and step-and-repeat / radial arrays. */
public final class SymmetryGate {
    private static int checks;
    private static void ok(boolean cond) { checks++; if (!cond) throw new AssertionError("SymmetryGate check " + checks); }
    private static void reject(Runnable r) {
        try { r.run(); } catch (IllegalArgumentException | IllegalStateException expected) { checks++; return; }
        throw new AssertionError("SymmetryGate expected rejection after check " + checks);
    }
    private static boolean near(V a, V b) { return a.distance(b) < 1e-9; }
    private static V centre(Shape s) { Bounds b = s.bounds(); return new V((b.minX + b.maxX) / 2, (b.minY + b.maxY) / 2); }
    private static Shape box(double x, double y, double w, double h) {
        return Shape.poly(Arrays.asList(new V(x, y), new V(x + w, y), new V(x + w, y + h), new V(x, y + h)), true, 0xff000000, 0xff336699, .5);
    }

    public static void main(String[] args) {
        V pivot = new V(60, 60);
        Shape stroke = Shape.poly(Arrays.asList(new V(70, 60), new V(80, 65)), false, 0xff000000, 0, 1.0);

        // Off: the stroke itself, unchanged.
        ok(Symmetry.off(pivot).expand(stroke).size() == 1);
        ok(Symmetry.off(pivot).expand(stroke).get(0) == stroke);
        ok(Symmetry.off(pivot).copies() == 1);
        ok(Symmetry.off(pivot).expand(null).isEmpty());

        // Rotation only: six copies, copy k turned k·60° about the pivot.
        Symmetry sixFold = new Symmetry(true, 6, false, pivot);
        List<Shape> rotOnly = sixFold.expand(stroke);
        ok(rotOnly.size() == 6 && sixFold.copies() == 6);
        ok(rotOnly.get(0) == stroke);
        ok(near(rotOnly.get(3).curves.get(0).a, new V(50, 60)));
        for (int k = 0; k < 6; k++) {
            double a = Math.toRadians(60 * k);
            ok(near(rotOnly.get(k).curves.get(0).a, new V(60 + 10 * Math.cos(a), 60 + 10 * Math.sin(a))));
            ok(rotOnly.get(k).width == stroke.width && rotOnly.get(k).stroke == stroke.stroke);
        }

        // Kaleidoscope: twelve copies; copy 1 is the reflection across the 0° axis.
        Symmetry kaleidoscope = new Symmetry(true, 6, true, pivot);
        List<Shape> mirrored = kaleidoscope.expand(stroke);
        ok(mirrored.size() == 12 && kaleidoscope.copies() == 12);
        ok(near(mirrored.get(1).curves.get(0).d, new V(80, 55)));
        // Every copy keeps its distance from the pivot (an isometry about the pivot).
        for (Shape s : mirrored) ok(Math.abs(s.curves.get(0).d.distance(pivot) - new V(80, 65).distance(pivot)) < 1e-9);
        // Dihedral group: mirrored copies are rotations of the first reflection.
        for (int k = 0; k < 6; k++) ok(near(mirrored.get(2 * k + 1).curves.get(0).d, Outline.transform(new V(80, 55), pivot, 60 * k, new V(0, 0))));
        // Guide rays: sector edges plus mirror lines between them.
        ok(kaleidoscope.guideAngles().length == 12 && Math.abs(kaleidoscope.guideAngles()[1] - 30) < 1e-12);
        ok(sixFold.guideAngles().length == 6 && Math.abs(sixFold.guideAngles()[1] - 60) < 1e-12);

        // A stroke on a mirror line maps onto itself: the coincident reflection is dropped, rotations are kept.
        Shape onAxis = Shape.poly(Arrays.asList(new V(65, 60), new V(75, 60)), false, 0xff000000, 0, 1.0);
        ok(new Symmetry(true, 4, true, pivot).expand(onAxis).size() == 4);
        ok(new Symmetry(true, 4, false, pivot).expand(onAxis).size() == 4);

        // Two axes with mirror: the full D2 group (four copies) for a general stroke.
        ok(new Symmetry(true, 2, true, pivot).expand(stroke).size() == 4);

        // Axis limits.
        reject(() -> new Symmetry(true, 1, false, pivot));
        reject(() -> new Symmetry(true, 25, false, pivot));
        ok(new Symmetry(true, 24, true, pivot).expand(stroke).size() == 48);

        // Eraser sweeps expand the same way and in the same order as shapes.
        List<V> sweep = Arrays.asList(new V(70, 60), new V(80, 65));
        List<List<V>> sweeps = kaleidoscope.expandSweep(sweep);
        ok(sweeps.size() == 12);
        for (int i = 0; i < 12; i++) ok(near(sweeps.get(i).get(1), mirrored.get(i).curves.get(0).d));
        ok(Symmetry.off(pivot).expandSweep(sweep).size() == 1);
        ok(kaleidoscope.expandSweep(Collections.emptyList()).size() == 1);

        // Commit: one revision, every copy appended above existing artwork, in expand order.
        Document doc = Document.fresh(false);
        Shape existing = box(0, 0, 5, 5);
        Document withArt = doc.shape(0, -1, existing);
        Document committed = kaleidoscope.commit(withArt, 0, stroke);
        ok(committed.layers.get(0).shapes.size() == 13);
        ok(committed.layers.get(0).shapes.get(0) == existing);
        for (int i = 0; i < 12; i++) ok(Symmetry.same(committed.layers.get(0).shapes.get(i + 1), mirrored.get(i)));
        ok(withArt.layers.get(0).shapes.size() == 1);
        ok(kaleidoscope.commit(withArt, 0, null) == withArt);
        Document locked = withArt.layer(0, withArt.layers.get(0).metadata("Artwork", true, true));
        reject(() -> kaleidoscope.commit(locked, 0, stroke));
        // Bézier and primitive shapes expand as closed filled paths too.
        Shape square = box(70, 55, 4, 4);
        Document squares = new Symmetry(true, 8, false, pivot).commit(doc, 0, square);
        ok(squares.layers.get(0).shapes.size() == 8);
        for (Shape s : squares.layers.get(0).shapes) ok(s.closed && s.fill == square.fill && Math.abs(centre(s).distance(pivot) - centre(square).distance(pivot)) < 1e-9);

        // Radial array (handoff): three more copies of the first object around the pivot.
        Document radial = ArrayBuilder.radial(committed, 0, Collections.singletonList(1), 4, pivot, true);
        ok(radial.layers.get(0).shapes.size() == 16);
        ok(near(radial.layers.get(0).shapes.get(13).curves.get(0).a, new V(60, 70)));
        ok(near(radial.layers.get(0).shapes.get(14).curves.get(0).a, new V(50, 60)));
        // Without turning, each copy keeps its orientation and its centre goes round the ring.
        Shape tile = box(68, 58, 4, 4);
        ArrayBuilder.Result ring = ArrayBuilder.radial(doc.shape(0, -1, tile), Collections.singletonList(new int[]{0, 0}), 4, pivot, false);
        ok(ring.document.layers.get(0).shapes.size() == 4 && ring.members.size() == 4);
        Shape quarter = ring.document.layers.get(0).shapes.get(1);
        ok(near(centre(quarter), new V(60, 70)));
        ok(Math.abs(quarter.bounds().maxX - quarter.bounds().minX - 4) < 1e-9);
        ok(near(quarter.curves.get(0).b.sub(quarter.curves.get(0).a), tile.curves.get(0).b.sub(tile.curves.get(0).a)));
        reject(() -> ArrayBuilder.radial(doc.shape(0, -1, tile), 0, Collections.singletonList(0), 1, pivot, true));
        reject(() -> ArrayBuilder.radial(doc.shape(0, -1, tile), 0, Collections.singletonList(0), 101, pivot, true));

        // Linear step and repeat (handoff): three copies stepping 5 mm right.
        Document linear = ArrayBuilder.linear(doc.shape(0, -1, stroke), 0, Collections.singletonList(0), 3, pivot, new V(5, 0), 0, 1.0);
        ok(linear.layers.get(0).shapes.size() == 4);
        for (int k = 1; k <= 3; k++) ok(near(linear.layers.get(0).shapes.get(k).curves.get(0).a, new V(70 + 5 * k, 60)));
        // Cumulative rotation and scale about the pivot, then the shift; stroke width stays fixed.
        Document spiral = ArrayBuilder.linear(doc.shape(0, -1, tile), 0, Collections.singletonList(0), 4, centre(tile), new V(10, 0), 90, .5);
        for (int k = 1; k <= 4; k++) {
            Shape s = spiral.layers.get(0).shapes.get(k);
            ok(near(centre(s), centre(tile).add(new V(10 * k, 0))));
            ok(Math.abs(s.bounds().maxX - s.bounds().minX - 4 * Math.pow(.5, k)) < 1e-9);
            ok(s.width == tile.width);
        }
        reject(() -> ArrayBuilder.linear(doc.shape(0, -1, tile), 0, Collections.singletonList(0), 0, pivot, new V(1, 0), 0, 1));
        reject(() -> ArrayBuilder.linear(doc.shape(0, -1, tile), 0, Collections.singletonList(0), 101, pivot, new V(1, 0), 0, 1));
        reject(() -> ArrayBuilder.linear(doc.shape(0, -1, tile), 0, Collections.singletonList(0), 3, pivot, new V(1, 0), 0, 20));
        reject(() -> ArrayBuilder.linear(doc.shape(0, -1, tile), 0, Collections.singletonList(1), 3, pivot, new V(1, 0), 0, 1));
        reject(() -> ArrayBuilder.linear(doc.shape(0, -1, tile), 0, Arrays.asList(0, 0), 3, pivot, new V(1, 0), 0, 1));

        // A selection spanning two layers: copies stay on their own layer, copy by copy, in selection paint order.
        Shape a = box(0, 0, 2, 2), b = box(3, 0, 2, 2), c = box(0, 10, 2, 2);
        Document two = doc.layers(Arrays.asList(new Layer("Back", true, false, Arrays.asList(a, b)), new Layer("Front", true, false, Collections.singletonList(c))));
        ArrayBuilder.Result spread = ArrayBuilder.linear(two, Arrays.asList(new int[]{1, 0}, new int[]{0, 1}, new int[]{0, 0}), 2, new V(0, 0), new V(0, 20), 0, 1);
        List<Shape> back = spread.document.layers.get(0).shapes, front = spread.document.layers.get(1).shapes;
        ok(back.size() == 6 && front.size() == 3);
        ok(back.get(0) == a && back.get(1) == b && front.get(0) == c);
        ok(near(back.get(2).curves.get(0).a, new V(0, 20)) && near(back.get(3).curves.get(0).a, new V(3, 20)));
        ok(near(back.get(4).curves.get(0).a, new V(0, 40)) && near(back.get(5).curves.get(0).a, new V(3, 40)));
        ok(near(front.get(2).curves.get(0).a, new V(0, 50)));
        ok(spread.members.size() == 9);
        ok(ObjectGroup.of(spread.document, spread.members, null).size() == 9);
        // The source revision is untouched, and a locked member layer is refused.
        ok(two.layers.get(0).shapes.size() == 2);
        Document lockedFront = two.layer(1, two.layers.get(1).metadata("Front", true, true));
        reject(() -> ArrayBuilder.linear(lockedFront, Collections.singletonList(new int[]{1, 0}), 2, new V(0, 0), new V(0, 20), 0, 1));
        // Operation limit: at most Document.MAX_OBJECTS new objects in one edit.
        List<Shape> many = new ArrayList<>();
        for (int i = 0; i < 30; i++) many.add(box(i, 0, .5, .5));
        Document crowd = doc.layer(0, doc.layers.get(0).shapes(many));
        List<Integer> all = new ArrayList<>();
        for (int i = 0; i < 30; i++) all.add(i);
        reject(() -> ArrayBuilder.linear(crowd, 0, all, 100, pivot, new V(0, 1), 0, 1));
        ok(ArrayBuilder.linear(crowd, 0, all, 50, pivot, new V(0, 1), 0, 1).layers.get(0).shapes.size() == 30 + 1500);

        System.out.println("PASS SymmetryGate: " + checks + " checks");
    }
}
