package com.vectordraw.core;

import java.util.*;
import static com.vectordraw.core.Document.*;
import static com.vectordraw.core.Geometry.*;

/** Multi-object selection: marquee hit rules, single-revision group edits, identity expiry and repeat offsets. */
public final class ObjectGroupGate {
    private static int checks;
    private static final V ZERO = new V(0, 0);
    private static void ok(boolean b, String what) { checks++; if (!b) throw new AssertionError("ObjectGroup: " + what); }
    private static void rejects(Runnable r, String what) {
        try { r.run(); } catch (IllegalArgumentException | IllegalStateException expected) { checks++; return; }
        throw new AssertionError("ObjectGroup accepted: " + what);
    }
    private static boolean near(double a, double b) { return Math.abs(a - b) < 1e-9; }
    private static boolean same(V a, V b) { return near(a.x, b.x) && near(a.y, b.y); }

    private static Shape rect(double x, double y, double w, double h) {
        V a = new V(x, y), b = new V(x + w, y), c = new V(x + w, y + h), d = new V(x, y + h);
        return new Shape(Arrays.asList(Cubic.line(a, b), Cubic.line(b, c), Cubic.line(c, d), Cubic.line(d, a)), true, 0xff000000, 0xff3366cc, .5);
    }
    private static Shape ring(double cx, double cy, double r) {
        double k = .5522847498 * r;
        V e = new V(cx + r, cy), s = new V(cx, cy + r), w = new V(cx - r, cy), n = new V(cx, cy - r);
        return new Shape(Arrays.asList(new Cubic(e, new V(cx + r, cy + k), new V(cx + k, cy + r), s), new Cubic(s, new V(cx - k, cy + r), new V(cx - r, cy + k), w),
            new Cubic(w, new V(cx - r, cy - k), new V(cx - k, cy - r), n), new Cubic(n, new V(cx + k, cy - r), new V(cx + r, cy - k), e)), true, 0xff000000, 0, .5);
    }
    private static Bounds b(Shape s) { return s.bounds(); }

    private static Document sample() {
        List<Shape> art = new ArrayList<>(Arrays.asList(rect(0, 0, 10, 10), rect(30, 0, 10, 20), ring(70, 10, 10), rect(100, 40, 5, 5)));
        List<Shape> top = new ArrayList<>(Collections.singletonList(rect(0, 40, 20, 5)));
        List<Shape> locked = new ArrayList<>(Collections.singletonList(rect(5, 5, 50, 50)));
        return new Document(Document.fresh(false).tile, false, Arrays.asList(new Layer("Art", true, false, art), new Layer("Top", true, false, top), new Layer("Locked", true, true, locked)));
    }

    public static void main(String[] args) {
        Document d = sample();

        // Marquee: partial overlap selects; locked layers never join; empty box gives null.
        ObjectGroup g = ObjectGroup.marquee(d, new V(-1, -1), new V(35, 5), ZERO);
        ok(g != null && g.size() == 2 && g.member(0, 0) && g.member(0, 1), "partial overlap selects both rectangles");
        ok(!g.member(2, 0), "locked layer excluded even though its box overlaps");
        ok(ObjectGroup.marquee(d, new V(200, 200), new V(210, 210), ZERO) == null, "empty marquee selects nothing");
        // A marquee wholly inside a hollow outline touches no path: not selected (outline semantics).
        ok(ObjectGroup.marquee(d, new V(66, 6), new V(74, 14), ZERO) == null, "marquee inside ring interior misses its outline");
        ok(ObjectGroup.marquee(d, new V(66, 6), new V(81, 14), ZERO).member(0, 2), "marquee crossing ring outline selects it");
        // Box in the ring's bounding-box corner but outside the curve: rejected by the sampled outline test.
        ok(ObjectGroup.marquee(d, new V(60.2, .2), new V(61.5, 1.5), ZERO) == null, "bounds-corner miss is not a hit");
        // Degenerate (zero-area) marquee crossing an edge still hits; segment clip handles vertical lines.
        ok(ObjectGroup.marquee(d, new V(5, -5), new V(5, 15), ZERO).member(0, 0), "zero-width marquee crossing an edge");
        ok(ObjectGroup.segmentHitsBox(new V(-5, 5), new V(15, 5), 0, 0, 10, 10), "segment through box");
        ok(!ObjectGroup.segmentHitsBox(new V(-5, -5), new V(-1, 20), 0, 0, 10, 10), "segment beside box");

        // Whole-drawing marquee: everything editable, ordered by layer then paint index.
        ObjectGroup all = ObjectGroup.marquee(d, new V(-100, -100), new V(300, 300), ZERO);
        ok(all.size() == 5, "all editable objects: " + all.size());
        ok(all.refs().get(4).layer == 1, "order is layer then paint index");

        // Move: one revision, every member shifted exactly, others untouched, group follows.
        ObjectGroup.Result moved = g.move(d, new V(3, -2));
        ok(near(b(moved.document.layers.get(0).shapes.get(0)).minX, 3) && near(b(moved.document.layers.get(0).shapes.get(1)).minY, -2), "members shifted");
        ok(moved.document.layers.get(0).shapes.get(2) == d.layers.get(0).shapes.get(2), "non-members keep identity");
        ok(moved.group.valid(moved.document) && !g.valid(moved.document), "group follows the new revision; old one expires");
        ok(!moved.group.valid(d), "new group is not valid against the old revision");

        // Outside edit expires the group (identity check), even at same indices.
        Document outside = d.shape(0, 1, rect(30, 0, 10, 21));
        ok(!g.valid(outside), "outside edit expires selection");
        rejects(() -> g.move(outside, new V(1, 1)), "move with expired selection");

        // Scale and rotate about the group centre through the handle drag API.
        Bounds gb = g.bounds(d);
        ok(near(gb.minX, 0) && near(gb.maxX, 40) && near(gb.maxY, 20), "group bounds");
        ObjectGroup.Drag drag = g.beginHandle(d, new V(40, 20), 5, 8, 2);
        ok(drag != null, "corner handle hit");
        ObjectGroup.Result scaled = drag.finish(d, new V(60, 30)); // corner from centre (20,10)→(40,20) to (60,30): factor 2
        Bounds sb = scaled.group.bounds(scaled.document);
        ok(near(sb.minX, -20) && near(sb.maxX, 60) && near(sb.minY, -10) && near(sb.maxY, 30), "group scaled ×2 about its centre");
        ok(near(scaled.document.layers.get(0).shapes.get(0).width, .5), "stroke width unchanged by scale");
        ObjectGroup.Drag rot = g.beginHandle(d, drag.frame.rotation(), 5, 8, 2);
        V c = drag.frame.center, r0 = drag.frame.rotation();
        V quarter = new V(c.x + (c.y - r0.y), c.y); // rotate the handle +90° around the centre
        ObjectGroup.Result turned = rot.finish(d, quarter);
        Bounds tb = turned.group.bounds(turned.document);
        ok(near(tb.maxX - tb.minX, 20) && near(tb.maxY - tb.minY, 40), "90° group rotation swaps extent");
        ok(near((tb.minX + tb.maxX) / 2, 20) && near((tb.minY + tb.maxY) / 2, 10), "rotation keeps the group centre");
        rejects(() -> drag.finish(moved.document, new V(1, 1)), "handle finish on changed drawing");
        ok(g.beginHandle(d, new V(500, 500), 5, 8, 2) == null, "miss returns no handle");
        ObjectGroup.Move mv = g.beginMove(d, new V(20, 10), 1);
        ok(mv != null && g.beginMove(d, new V(90, 90), 1) == null, "move starts only inside the frame");
        ok(near(b(mv.finish(d, new V(25, 10)).document.layers.get(0).shapes.get(1)).minX, 35), "move gesture finish");

        // Duplicate: copies appended in order, become the selection, originals intact.
        ObjectGroup.Result dup = all.duplicate(d, new V(0, 100));
        ok(dup.document.layers.get(0).shapes.size() == 8 && dup.document.layers.get(1).shapes.size() == 2, "copies appended per layer");
        ok(dup.group.size() == 5 && dup.group.member(0, 4) && dup.group.member(0, 7) && dup.group.member(1, 1), "copies selected");
        ok(near(b(dup.document.layers.get(0).shapes.get(6)).minY, 100), "copy order preserved (ring copy shifted)");
        ok(dup.document.layers.get(0).shapes.get(2) == d.layers.get(0).shapes.get(2), "originals untouched");

        // Delete removes exactly the members.
        ObjectGroup mixed = ObjectGroup.of(d, Arrays.asList(new int[]{0, 3}, new int[]{0, 0}, new int[]{1, 0}, new int[]{0, 3}), ZERO);
        ok(mixed.size() == 3, "explicit membership de-duplicates");
        Document del = mixed.delete(d);
        ok(del.layers.get(0).shapes.size() == 2 && del.layers.get(1).shapes.isEmpty(), "delete counts");
        ok(del.layers.get(0).shapes.get(0) == d.layers.get(0).shapes.get(1) && del.layers.get(0).shapes.get(1) == d.layers.get(0).shapes.get(2), "survivors keep order and identity");
        ok(del.layers.get(2).shapes.size() == 1, "locked layer unchanged");
        rejects(() -> ObjectGroup.of(d, Collections.singletonList(new int[]{2, 0}), ZERO), "locked member");
        rejects(() -> ObjectGroup.of(d, Collections.singletonList(new int[]{0, 9}), ZERO), "missing member");

        // Toggle membership.
        ObjectGroup t1 = g.toggle(d, 0, 2);
        ok(t1.size() == 3 && t1.member(0, 2), "toggle adds");
        ok(t1.toggle(d, 0, 0).size() == 2 && !t1.toggle(d, 0, 0).member(0, 0), "toggle removes");
        ok(ObjectGroup.of(d, Collections.singletonList(new int[]{0, 0}), ZERO).toggle(d, 0, 0) == null, "toggling the last member empties");

        // Align and distribute.
        ObjectGroup three = ObjectGroup.of(d, Arrays.asList(new int[]{0, 0}, new int[]{0, 1}, new int[]{0, 2}), ZERO);
        Document left = three.align(d, ObjectGroup.Align.LEFT).document;
        for (int i = 0; i < 3; i++) ok(near(b(left.layers.get(0).shapes.get(i)).minX, 0), "left edges equal " + i);
        Document bottom = three.align(d, ObjectGroup.Align.BOTTOM).document;
        for (int i = 0; i < 3; i++) ok(near(b(bottom.layers.get(0).shapes.get(i)).maxY, 20), "bottom edges equal " + i);
        ok(near(b(bottom.layers.get(0).shapes.get(0)).minX, 0), "vertical align keeps x");
        Document mid = three.align(d, ObjectGroup.Align.MIDDLE).document;
        for (int i = 0; i < 3; i++) { Bounds m = b(mid.layers.get(0).shapes.get(i)); ok(near((m.minY + m.maxY) / 2, 10), "middles equal " + i); }
        Document centre = three.align(d, ObjectGroup.Align.CENTER).document;
        for (int i = 0; i < 3; i++) { Bounds m = b(centre.layers.get(0).shapes.get(i)); ok(near((m.minX + m.maxX) / 2, 40), "centres equal " + i); }
        // Centres 5, 35, 70 → distributed 5, 37.5, 70.
        Document spread = three.align(d, ObjectGroup.Align.DISTRIBUTE_X).document;
        Bounds s1 = b(spread.layers.get(0).shapes.get(1));
        ok(near((s1.minX + s1.maxX) / 2, 37.5), "middle object centred between outer two");
        ok(spread.layers.get(0).shapes.get(0) == d.layers.get(0).shapes.get(0) && near(b(spread.layers.get(0).shapes.get(2)).minX, 60), "outer objects fixed");
        rejects(() -> g.align(d, ObjectGroup.Align.DISTRIBUTE_Y), "distribute needs three");
        rejects(() -> ObjectGroup.of(d, Collections.singletonList(new int[]{0, 0}), ZERO).align(d, ObjectGroup.Align.LEFT), "align needs two");
        // Align then undo is the original revision: history stores whole revisions.
        ok(near(b(d.layers.get(0).shapes.get(1)).minX, 30) && three.valid(d), "base revision untouched by align");

        // Repeat documents: the marquee is tested in canonical space through the cell offset.
        Document rep = Document.fresh(true);
        Tile tile = rep.tile;
        rep = rep.layers(Collections.singletonList(new Layer("Tile art", true, false, Collections.singletonList(rect(1, 1, 2, 2)))));
        // One cell to the right and down: a genuine neighbouring copy of the canonical cell.
        V cell = new V(tile.width() / tile.cols, tile.height() / tile.rows);
        ok(same(tile.cellOrigin(cell.add(new V(.5, .5))), cell), "cell origin is one tile step");
        ObjectGroup inCell = ObjectGroup.marquee(rep, cell.add(new V(0, 0)), cell.add(new V(4, 4)), cell);
        ok(inCell != null && inCell.size() == 1 && inCell.offset == cell, "repeat copy selected through cell offset");
        ok(tile.width() > 4 && tile.height() > 4 && ObjectGroup.marquee(rep, cell, cell.add(new V(4, 4)), ZERO) == null, "without offset the copy is elsewhere");
        ok(inCell.contains(rep, cell.add(new V(2, 2)), 0) && !inCell.contains(rep, new V(2, 2).add(cell.mul(3)), 0), "contains uses offset");
        ObjectGroup.Drag repDrag = inCell.beginHandle(rep, cell.add(new V(3, 3)), .5, 1, .3);
        ok(repDrag != null, "repeat corner handle hit at offset");
        Bounds rb = repDrag.finish(rep, cell.add(new V(4, 4))).document.layers.get(0).shapes.get(0).bounds();
        ok(near(rb.minX, 0) && near(rb.maxX, 4), "repeat scale pivots at canonical centre: " + rb.minX + " " + rb.maxX);

        System.out.println("ObjectGroupGate OK (" + checks + " checks)");
    }
}
