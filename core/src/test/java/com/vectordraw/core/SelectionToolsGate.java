package com.vectordraw.core;

import java.util.*;
import static com.vectordraw.core.Document.*;
import static com.vectordraw.core.Geometry.*;

/** Build 039: selection-level mirror, two-point alignment and repeat last; region fill recolour; rail and command policy. */
public final class SelectionToolsGate {
    private static int checks;
    private static void ok(boolean cond) { checks++; if (!cond) throw new AssertionError("SelectionToolsGate check " + checks); }
    private static void reject(Runnable r) {
        try { r.run(); } catch (IllegalArgumentException | IllegalStateException expected) { checks++; return; }
        throw new AssertionError("SelectionToolsGate expected rejection after check " + checks);
    }
    private static boolean near(V a, V b) { return a.distance(b) < 1e-9; }
    private static Shape box(double x, double y, double w, double h, int stroke, int fill) {
        return Shape.poly(Arrays.asList(new V(x, y), new V(x + w, y), new V(x + w, y + h), new V(x, y + h)), true, stroke, fill, .5);
    }
    private static Shape line(double x0, double y0, double x1, double y1) {
        return Shape.poly(Arrays.asList(new V(x0, y0), new V(x1, y1)), false, 0xff000000, 0, .3);
    }

    public static void main(String[] args) {
        int ink = 0xff213345;
        Shape a = box(10, 10, 10, 5, ink, 0), b = box(40, 10, 5, 5, ink, 0), other = box(0, 40, 5, 5, ink, 0);
        Document d = Document.fresh(false).layer(0, new Layer("Art", true, false, Arrays.asList(a, b, other)));

        // Mirror one object across the vertical line x = 30: only that object moves; the line becomes the last transform.
        Document m = ObjectEditing.mirror(d, 0, 0, new V(30, 0), new V(30, 1), false);
        ok(m.layers.get(0).shapes.size() == 3);
        Bounds mb = m.layers.get(0).shapes.get(0).bounds();
        ok(Math.abs(mb.minX - 40) < 1e-9 && Math.abs(mb.maxX - 50) < 1e-9 && Math.abs(mb.minY - 10) < 1e-9);
        ok(m.layers.get(0).shapes.get(1) == b && m.layers.get(0).shapes.get(2) == other);
        ok(m.construction.last != null && near(m.construction.last.map(new V(20, 3)), new V(40, 3)));
        ok(d.construction.last == null);
        // Mirror as a copy keeps the original and appends the reflection.
        Document mc = ObjectEditing.mirror(d, 0, 0, new V(30, 0), new V(30, 1), true);
        ok(mc.layers.get(0).shapes.size() == 4 && mc.layers.get(0).shapes.get(0) == a);
        ok(Math.abs(mc.layers.get(0).shapes.get(3).bounds().minX - 40) < 1e-9);
        // Mirroring twice restores every point.
        Document back = ObjectEditing.mirror(m, 0, 0, new V(30, 0), new V(30, 1), false);
        for (int i = 0; i < a.curves.size(); i++) ok(near(back.layers.get(0).shapes.get(0).curves.get(i).a, a.curves.get(i).a));
        // A diagonal mirror line maps (x, y) to (y, x) for the line y = x.
        Document diag = ObjectEditing.mirror(d, 0, 1, new V(0, 0), new V(1, 1), false);
        ok(near(diag.layers.get(0).shapes.get(1).curves.get(0).a, new V(10, 40)));
        reject(() -> ObjectEditing.mirror(d, 0, 0, new V(1, 1), new V(1, 1), false));
        reject(() -> ObjectEditing.mirror(d, 0, 7, new V(0, 0), new V(0, 1), false));
        Document lockedDoc = d.layer(0, d.layers.get(0).metadata("Art", true, true));
        reject(() -> ObjectEditing.mirror(lockedDoc, 0, 0, new V(0, 0), new V(0, 1), false));

        // Two-point alignment of one object: corners (10,10),(20,10) onto (50,50),(50,60): rotate 90°, keep size.
        Document al = ObjectEditing.alignPoints(d, 0, 0, new V(10, 10), new V(20, 10), new V(50, 50), new V(50, 60), false, false);
        Shape aligned = al.layers.get(0).shapes.get(0);
        ok(near(aligned.curves.get(0).a, new V(50, 50)) && near(aligned.curves.get(0).d, new V(50, 60)));
        ok(al.layers.get(0).shapes.get(1) == b);
        ok(aligned.width == a.width);
        // Unequal distances need scaling; with it the object grows uniformly.
        reject(() -> ObjectEditing.alignPoints(d, 0, 0, new V(10, 10), new V(20, 10), new V(0, 0), new V(30, 0), false, false));
        Document grown = ObjectEditing.alignPoints(d, 0, 0, new V(10, 10), new V(20, 10), new V(0, 0), new V(30, 0), true, true);
        Bounds gb = grown.layers.get(0).shapes.get(3).bounds();
        ok(grown.layers.get(0).shapes.size() == 4 && Math.abs(gb.maxX - gb.minX - 30) < 1e-9 && Math.abs(gb.maxY - gb.minY - 15) < 1e-9);
        ok(grown.layers.get(0).shapes.get(3).width == a.width);

        // Repeat last: the recorded transform applied as a copy to the new copy builds a series.
        Construction.Transform step = ObjectEditing.similarity(new V(15, 12.5), 0, 1, new V(12, 0));
        ok(near(step.map(new V(10, 10)), new V(22, 10)));
        Document s1 = ObjectEditing.apply(d, 0, 0, step, true);
        Document s2 = ObjectEditing.apply(s1, 0, 3, s1.construction.last, true);
        ok(s2.layers.get(0).shapes.size() == 5);
        ok(near(s2.layers.get(0).shapes.get(4).curves.get(0).a, new V(34, 10)));
        // The similarity used by Repeat last matches ObjectEditing.transform's mapping exactly.
        Construction.Transform turn = ObjectEditing.similarity(new V(15, 12.5), 30, 1.5, new V(2, -3));
        Document viaTransform = ObjectEditing.transform(d, 0, 0, new V(15, 12.5), 30, 1.5, new V(2, -3), false);
        Document viaApply = ObjectEditing.apply(d, 0, 0, turn, false);
        for (int i = 0; i < a.curves.size(); i++) ok(near(viaTransform.layers.get(0).shapes.get(0).curves.get(i).b, viaApply.layers.get(0).shapes.get(0).curves.get(i).b));

        // Groups: the same transform on every member, across layers, in one revision.
        Document two = d.layers(Arrays.asList(d.layers.get(0), new Layer("Top", true, false, Collections.singletonList(box(60, 60, 4, 4, ink, 0)))));
        ObjectGroup g = ObjectGroup.of(two, Arrays.asList(new int[]{0, 0}, new int[]{1, 0}), null);
        ObjectGroup.Result gm = g.mirror(two, new V(0, 30), new V(1, 30), false);
        ok(gm.group.valid(gm.document) && gm.group.size() == 2);
        ok(Math.abs(gm.document.layers.get(0).shapes.get(0).bounds().minY - 45) < 1e-9);
        ok(Math.abs(gm.document.layers.get(1).shapes.get(0).bounds().maxY - 0) < 1e-9);
        ok(gm.document.layers.get(0).shapes.get(1) == b);
        ok(!g.valid(gm.document));
        ObjectGroup.Result gc = g.alignPoints(two, new V(10, 10), new V(20, 10), new V(10, 110), new V(20, 110), false, true);
        ok(gc.document.layers.get(0).shapes.size() == 4 && gc.document.layers.get(1).shapes.size() == 2);
        ok(gc.group.valid(gc.document) && gc.group.member(0, 3) && gc.group.member(1, 1) && !gc.group.member(0, 0));
        ok(Math.abs(gc.document.layers.get(1).shapes.get(1).bounds().minY - 160) < 1e-9);
        ok(gc.document.construction.last != null);
        ObjectGroup.Result again = gc.group.apply(gc.document, gc.document.construction.last, true);
        ok(again.document.layers.get(0).shapes.size() == 5 && Math.abs(again.document.layers.get(0).shapes.get(4).bounds().minY - 210) < 1e-9);
        ok(g.members().size() == 2 && g.members().get(1)[0] == 1);

        // Region fill: a refill of the same region recolours the earlier fill instead of stacking another.
        Shape frame = box(0, 0, 20, 20, ink, 0);
        Document regions = Document.fresh(false).shape(0, -1, frame).shape(0, -1, line(10, -1, 10, 21));
        Document first = RegionFill.fill(regions, 0, new V(5, 5), 0xff112233);
        ok(first.layers.get(0).shapes.size() == 3 && first.layers.get(0).shapes.get(0).fill == 0xff112233);
        Document recolour = RegionFill.fill(first, 0, new V(4, 12), 0xff445566);
        ok(recolour.layers.get(0).shapes.size() == 3);
        ok(recolour.layers.get(0).shapes.get(0).fill == 0xff445566);
        ok(recolour.layers.get(0).shapes.get(0).contours.equals(first.layers.get(0).shapes.get(0).contours));
        ok(recolour.layers.get(0).shapes.get(1) == frame);
        ok(RegionFill.fill(recolour, 0, new V(5, 5), 0xff445566) == recolour);
        // The neighbouring region is new artwork; then each region recolours on its own.
        Document right = RegionFill.fill(recolour, 0, new V(15, 5), 0xff778899);
        ok(right.layers.get(0).shapes.size() == 4);
        Document rightAgain = RegionFill.fill(right, 0, new V(15, 15), 0xff000001);
        ok(rightAgain.layers.get(0).shapes.size() == 4);
        int recoloured = 0;
        for (Shape s : rightAgain.layers.get(0).shapes) if (s.fill == 0xff000001) recoloured++;
        ok(recoloured == 1);
        for (Shape s : rightAgain.layers.get(0).shapes) if (s.fill == 0xff445566) recoloured++;
        ok(recoloured == 2);
        // A brush-like unstroked shape with different bounds is not mistaken for the region.
        Shape blob = box(1, 1, 8, 18, 0, 0xffabcdef);
        Document withBlob = first.shape(0, -1, blob);
        ok(RegionFill.fill(withBlob, 0, new V(5, 5), 0xff000002).layers.get(0).shapes.get(3) == blob);
        ok(RegionFill.fill(withBlob, 0, new V(5, 5), 0xff000002).layers.get(0).shapes.size() == 4);
        // A region with a hole still matches itself on refill.
        Document holed = Document.fresh(false).shape(0, -1, frame).shape(0, -1, box(5, 5, 10, 10, ink, 0));
        Document ringFill = RegionFill.fill(holed, 0, new V(2, 2), 0xff010101);
        ok(ringFill.layers.get(0).shapes.get(0).contours.size() == 2);
        ok(RegionFill.fill(ringFill, 0, new V(18, 18), 0xff020202).layers.get(0).shapes.size() == 3);
        ok(Math.abs(RegionFill.area(ringFill.layers.get(0).shapes.get(0)) - 300) < 1e-6);

        // 039 rail: four grouped buttons; each tool lights exactly one, plain drawing and view modes none.
        String[] rail = {"Bézier", "Select", "Eraser", "Fill"};
        String[] grouped = {"Pen", "Line", "Rect", "Ellipse", "Trace", "Select", "Node", "Sample", "Erase", "Object erase", "Filled erase", "Scissors", "Knife", "Fill", "Region fill"};
        String[] none = {"Pencil", "Pan", "Move layer", "Measure distance", "Measure angle", "Align points"};
        for (String t : grouped) { int hits = 0; for (String r : rail) if (WorkspaceLayout.activeRail(t, r)) hits++; ok(hits == 1); }
        for (String t : none) for (String r : rail) ok(!WorkspaceLayout.activeRail(t, r));
        ok(WorkspaceLayout.activeRail("Node", "Nodes") && !WorkspaceLayout.activeRail("Select", "Nodes"));
        ok(WorkspaceLayout.activeRail("Line", "Shapes") && WorkspaceLayout.activeRail("Trace", "Stencils") && WorkspaceLayout.activeRail("Pan", "Pan"));
        for (String r : rail) ok(!WorkspaceLayout.railIcon(r).isEmpty());

        // Commands: nudge needs a selection and an editable layer for the active tool; array needs an editable object.
        for (int bits = 0; bits < 32; bits++) {
            boolean selected = (bits & 1) != 0, node = (bits & 2) != 0, locked = (bits & 4) != 0, clip = (bits & 8) != 0, handle = (bits & 16) != 0;
            String block = locked ? "Locked" : null, unclipped = locked ? "Locked" : clip ? "Clipped" : null;
            EditorCommands.State s = new EditorCommands.State(node ? "Node" : "Select", 0, selected, handle, false, block, unclipped, block, unclipped, false, false, true);
            ok((EditorCommands.unavailable(EditorCommands.Id.NUDGE, s) == null) == (selected && !locked && (node || !clip)));
            ok((EditorCommands.unavailable(EditorCommands.Id.ARRAY, s) == null) == (selected && !locked && !clip));
            ok(EditorCommands.unavailable(EditorCommands.Id.SYMMETRY, s) == null);
        }

        System.out.println("PASS SelectionToolsGate: " + checks + " checks");
    }
}
