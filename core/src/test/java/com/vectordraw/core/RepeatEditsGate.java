package com.vectordraw.core;

import java.util.*;
import static com.vectordraw.core.Document.*;
import static com.vectordraw.core.Geometry.*;

/** Touch and sweep edits in a linked repeat: every drawn copy edits the one source, including across tile seams. */
public final class RepeatEditsGate {
    private static int checks;
    private static final int INK = 0xff000000, RED = 0xffcc0000;
    private static void ok(boolean b, String what) { checks++; if (!b) throw new AssertionError("RepeatEdits: " + what); }
    private static void rejects(Runnable r, String what) {
        try { r.run(); } catch (IllegalArgumentException | IllegalStateException expected) { checks++; return; }
        throw new AssertionError("RepeatEdits accepted: " + what);
    }
    private static V v(double x, double y) { return new V(x, y); }
    private static Shape rect(double x, double y, double w, double h, int stroke, int fill) {
        return Shape.poly(Arrays.asList(v(x, y), v(x + w, y), v(x + w, y + h), v(x, y + h)), true, stroke, fill, .5);
    }
    private static Shape line(double x0, double y0, double x1, double y1) {
        return Shape.poly(Arrays.asList(v(x0, y0), v(x1, y1)), false, INK, 0, .5);
    }
    private static Document tess(Shape... shapes) {
        Document d = Document.fresh(true);
        for (Shape s : shapes) d = d.shape(0, -1, s);
        return d;
    }
    private static List<Shape> shapes(Document d) { return d.layers.get(0).shapes; }
    private static double area(Shape s) {
        double a = 0;
        for (List<V> q : PrecisionEdit.flatten(s, PrecisionEdit.FLATNESS))
            for (int i = 0; i < q.size(); i++) { V p = q.get(i), n = q.get((i + 1) % q.size()); a += p.x * n.y - n.x * p.y; }
        return Math.abs(a) / 2;
    }
    /** True when some stored stroke passes within r of p. */
    private static boolean covers(Document d, V p, double r) {
        for (Shape s : shapes(d)) for (Cubic c : s.edges()) if (segmentDistance(p, c.a, c.d) <= r) return true;
        return false;
    }

    public static void main(String[] args) {
        // Instance enumeration: manual drawings have only the zero offset; the touched copy comes first; undrawn copies are excluded.
        Document manual = Document.fresh(false).shape(0, -1, rect(1, 1, 5, 5, INK, 0));
        List<V> zero = RepeatEdits.instances(manual, 0, RepeatEdits.around(Collections.singletonList(v(500, 500)), 0));
        ok(zero.size() == 1 && zero.get(0).x == 0 && zero.get(0).y == 0, "manual drawing has the zero offset only");
        Document motif = tess(rect(1, 1, 5, 5, INK, 0));
        List<V> hit = RepeatEdits.instances(motif, 0, RepeatEdits.around(Collections.singletonList(v(43, 3)), 0));
        ok(hit.size() == 1 && hit.get(0).distance(v(40, 0)) == 0, "touch on the right-hand copy maps to offset (40, 0)");
        ok(RepeatEdits.instances(motif, 0, RepeatEdits.around(Collections.singletonList(v(500, 500)), 0)).isEmpty(), "no drawn copy far off the page");
        ok(RepeatEdits.instances(motif, 0, RepeatEdits.around(Collections.singletonList(v(20, 20)), 0)).isEmpty(), "a gap between copies reaches nothing");

        // Segment eraser across a seam: the stroke runs from x=30 to x=50 and crosses the right edge of the source cell at x=40.
        // At document x=5 the visible part is the copy at offset (-40, 0), i.e. source x=45.
        Document seam = tess(line(30, 20, 50, 20));
        Document viaCopy = RepeatEdits.erase(seam, 0, Arrays.asList(v(5, 18), v(5, 22)), 1, .001, false);
        Document direct = RepeatEdits.erase(seam, 0, Arrays.asList(v(45, 18), v(45, 22)), 1, .001, false);
        ok(shapes(viaCopy).size() == 2, "erasing the left copy splits the source stroke");
        ok(!covers(viaCopy, v(45, 20), .5) && covers(viaCopy, v(35, 20), .01) && covers(viaCopy, v(49, 20), .01), "gap at source x=45 only");
        ok(shapes(direct).size() == 2 && shapes(direct).get(0).bounds().maxX == shapes(viaCopy).get(0).bounds().maxX
                && shapes(direct).get(1).bounds().minX == shapes(viaCopy).get(1).bounds().minX, "erasing a copy equals erasing the source");
        // The right-hand copy of the same stroke (offset 40) is drawn too: a sweep at x=85 is off the page and reaches no drawn copy.
        ok(RepeatEdits.erase(seam, 0, Arrays.asList(v(125, 18), v(125, 22)), 1, .001, false) == seam, "off-page sweep changes nothing");

        // Object eraser removes the whole source object from a copy; a sweep in empty space leaves the document identical.
        Document object = tess(rect(2, 2, 4, 4, INK, RED));
        ok(shapes(RepeatEdits.erase(object, 0, Arrays.asList(v(43, 3), v(44, 4)), .5, .001, true)).isEmpty(), "object erase on a copy");
        ok(RepeatEdits.erase(object, 0, Arrays.asList(v(20, 20), v(21, 21)), .5, .001, true) == object, "object erase in a gap is a no-op");

        // Manual drawings behave exactly as before.
        Document plain = Document.fresh(false).shape(0, -1, line(10, 10, 30, 10));
        List<V> sweep = Arrays.asList(v(20, 8), v(20, 12));
        ok(shapes(RepeatEdits.erase(plain, 0, sweep, 1, .001, false)).size() == shapes(ManualEdit.erase(plain, 0, sweep, 1, .001, false)).size(), "manual erase unchanged");

        // Object fill from a copy; the topmost visible object wins even when it is a different instance.
        Document outline = tess(rect(2, 2, 6, 6, INK, 0));
        Document filled = RepeatEdits.fill(outline, 0, v(45, 5), RED, 0);
        ok(shapes(filled).get(0).fill == RED, "fill a copy fills the source");
        ok(RepeatEdits.fill(outline, 0, v(20, 20), RED, 0) == outline, "fill in empty space is a no-op");
        // Shape 1 is stored at x=-38..-30, so its copy at offset (40, 0) covers x=2..10 over shape 0.
        Document stacked = tess(rect(2, 2, 8, 8, INK, 0), rect(-38, 2, 8, 8, INK, 0));
        Document topFill = RepeatEdits.fill(stacked, 0, v(5, 5), RED, 0);
        ok(shapes(topFill).get(1).fill == RED && shapes(topFill).get(0).fill == 0, "topmost instance wins");

        // Region fill bounded by the tile outline: the face is the tile itself, area w*h, stored in source coordinates.
        Document tile = Document.fresh(true);
        tile = tile.shape(0, -1, TileEdges.outline(tile.tile, INK, 0, .5));
        Document region = RepeatEdits.regionFill(tile, 0, v(60, 20), RED);
        Shape face = shapes(region).get(0);
        ok(shapes(region).size() == 2 && face.fill == RED && (face.stroke >>> 24) == 0, "face inserted below strokes");
        ok(Math.abs(area(face) - 1600) < .5, "tile face area " + area(face));
        Bounds fb = face.bounds();
        ok(fb.minX > -5 && fb.maxX < 45 && fb.minY > -5 && fb.maxY < 45, "face stored in the source cell");
        // Multi-node custom edges: the outline of a wavy tile still bounds exactly one tile of area w*h, from any cell.
        List<Cubic> top = Arrays.asList(new Cubic(v(0, 0), v(4, 2), v(9, 4), v(13, 3)), new Cubic(v(13, 3), v(17, 2), v(22, -4), v(27, -3)), new Cubic(v(27, -3), v(32, -2), v(36, 0), v(40, 0)));
        List<Cubic> left = Arrays.asList(new Cubic(v(0, 0), v(3, 8), v(-3, 15), v(0, 20)), new Cubic(v(0, 20), v(3, 25), v(2, 33), v(0, 40)));
        Document wavy = Document.fresh(true);
        wavy = wavy.tile(wavy.tile.edges(top, left));
        wavy = wavy.shape(0, -1, TileEdges.outline(wavy.tile, INK, 0, .5));
        for (V tap : new V[]{v(20, 20), v(-20, 60), v(65, -15)}) {
            Shape wf = shapes(RepeatEdits.regionFill(wavy, 0, tap, RED)).get(0);
            ok(Math.abs(area(wf) - 1600) < .5, "wavy tile face area " + area(wf) + " from " + tap.x + "," + tap.y);
        }
        // A square drawn across the seam (x 35..45) closes a region in the neighbouring cell too.
        Document across = tess(rect(35, 15, 10, 10, INK, 0));
        Shape square = shapes(RepeatEdits.regionFill(across, 0, v(42, 20), RED)).get(0);
        Bounds sb = square.bounds();
        ok(Math.abs(area(square) - 100) < .01 && Math.abs(sb.minX + 5) < 1e-6 && Math.abs(sb.maxX - 5) < 1e-6, "seam-crossing region in cell coordinates");
        rejects(() -> RepeatEdits.regionFill(tess(line(0, 10, 10, 10)), 0, v(5, 20), RED), "open boundary");
        // SM-T510 regression: the default wavy tile, its outline, and a pen stroke across the seam that ends by retracing itself
        // (55.22 back to 54.92), as a hand-drawn stroke often does. Every cell fills with the whole tile face.
        Document hand = Document.fresh(true);
        List<Cubic> chain = new ArrayList<>();
        double[] xs = {24.87, 27.4, 33.4, 37.5, 40.04, 55.22, 54.92};
        for (int i = 1; i < xs.length; i++) chain.add(Cubic.line(v(xs[i - 1], 19.91), v(xs[i], 19.91)));
        hand = hand.shape(0, -1, new Shape(chain, false, INK, 0, .65));
        hand = hand.shape(0, -1, TileEdges.outline(hand.tile, INK, 0, .65));
        for (V tap : new V[]{v(59, 49.7), v(20, 30), v(5, 5), v(-20, -20)}) {
            Shape hf = shapes(RepeatEdits.regionFill(hand, 0, tap, RED)).get(0);
            ok(Math.abs(area(hf) - 1600) < .5 && ManualEdit.contains(hf, tap.sub(hand.tile.cellOrigin(tap))), "retraced stroke cell fills from " + tap.x + "," + tap.y + ": area " + area(hf));
        }
        // Four separate sides drawn as independent lines: none alone contains the tap, so the search box has to grow to find them.
        Document sides = tess(line(10, 10, 30, 10), line(30, 10, 30, 30), line(30, 30, 10, 30), line(10, 30, 10, 10));
        ok(Math.abs(area(shapes(RepeatEdits.regionFill(sides, 0, v(20, 20), RED)).get(0)) - 400) < .01, "region closed by separate lines");
        Document plainRegion = Document.fresh(false).shape(0, -1, rect(10, 10, 10, 10, INK, 0));
        ok(Math.abs(area(shapes(RepeatEdits.regionFill(plainRegion, 0, v(15, 15), RED)).get(0)) - 100) < .01, "manual region fill unchanged");

        // Scissors and knife target the touched copy.
        Document cut = RepeatEdits.scissors(tess(line(2, 30, 12, 30)), 0, v(47, 30), 1);
        ok(cut != null && shapes(cut).size() == 2, "scissors on a copy splits the source");
        ok(RepeatEdits.scissors(tess(line(2, 30, 12, 30)), 0, v(20, 20), 1) == null, "scissors miss");
        RepeatEdits.Target knife = RepeatEdits.fillOnlyAt(tess(rect(2, 2, 8, 8, 0, RED)), 0, v(45, 5));
        ok(knife != null && knife.shape == 0 && knife.offset.distance(v(40, 0)) == 0, "knife target on a copy");
        ok(RepeatEdits.fillOnlyAt(tess(rect(2, 2, 8, 8, INK, RED)), 0, v(45, 5)) == null, "knife needs a fill-only object");

        // Construction transforms: shifted(o) maps p to map(p + o) - o for rotation, scale, flips and shift alike.
        Random random = new Random(37);
        for (int k = 0; k < 200; k++) {
            Construction.Transform t = new Construction.Transform(v(random.nextDouble() * 80 - 40, random.nextDouble() * 80 - 40), v(random.nextDouble() * 20 - 10, random.nextDouble() * 20 - 10),
                    random.nextDouble() * 720 - 360, .1 + random.nextDouble() * 4, random.nextBoolean(), random.nextBoolean());
            V o = v(40 * (random.nextInt(5) - 2), 40 * (random.nextInt(5) - 2)), p = v(random.nextDouble() * 120 - 40, random.nextDouble() * 120 - 40);
            ok(t.shifted(o).map(p).distance(t.map(p.add(o)).sub(o)) < 1e-9, "shifted transform conjugates by the copy offset");
        }
        // Two-point alignment picked on the right-hand copy: both source anchors come from that copy, and after the transform that
        // copy's points land exactly on the targets (rotation by 90 degrees, lengths equal).
        Document align = tess(line(1, 1, 5, 1));
        RepeatEdits.Anchor s1 = RepeatEdits.anchor(align, 0, v(41.2, 1.1), 1), s2 = RepeatEdits.anchorOn(align, 0, v(44.9, .9), 1, s1.offset);
        ok(s1 != null && s2 != null && s1.point.distance(v(41, 1)) == 0 && s2.point.distance(v(45, 1)) == 0 && s1.offset.distance(v(40, 0)) == 0, "anchors on the touched copy");
        ok(RepeatEdits.anchorOn(align, 0, v(5, 1), 1, s1.offset) == null, "second point must be on the same copy");
        Construction.Transform turn = Construction.align(s1.point, s2.point, v(50, 10), v(50, 14), false).shifted(s1.offset);
        Shape moved = shapes(turn.apply(align, 0, false)).get(0);
        V a0 = moved.curves.get(0).a.add(s1.offset), a1 = moved.curves.get(moved.curves.size() - 1).d.add(s1.offset);
        ok(a0.distance(v(50, 10)) < 1e-9 && a1.distance(v(50, 14)) < 1e-9, "aligned copy lands on the targets");
        ok(turn.apply(align, 0, false).construction.last != null, "repeat-last-transform is recorded in source coordinates");

        // Expand repeat: one independent object per drawn copy, at the drawn position, on a manual page of the same size.
        Document linked = tess(rect(2, 2, 6, 6, INK, RED), line(30, 20, 50, 20));
        linked = linked.shape(0, -1, TileEdges.outline(linked.tile, INK, 0, .5));
        Document expanded = RepeatEdits.expand(linked);
        int drawn = 0;
        for (Shape s : shapes(linked)) drawn += linked.offsets(s.bounds(), s.width / 2).size();
        ok(!expanded.repeat && shapes(expanded).size() == drawn && RepeatEdits.expandedObjects(linked) == drawn, "one object per drawn copy: " + drawn);
        ok(expanded.width() == 120 && expanded.height() == 120 && expanded.x() == 0 && expanded.y() == 0, "page kept, moved to the origin");
        // Copy k of shape 0 sits at its instance offset, shifted by the old page origin (-40, -40).
        List<V> offsets0 = linked.offsets(shapes(linked).get(0).bounds(), shapes(linked).get(0).width / 2);
        for (int k = 0; k < offsets0.size(); k++) {
            Bounds want = shapes(linked).get(0).shift(offsets0.get(k).add(v(40, 40))).bounds(), got = shapes(expanded).get(k).bounds();
            ok(Math.abs(want.minX - got.minX) < 1e-9 && Math.abs(want.minY - got.minY) < 1e-9 && shapes(expanded).get(k).fill == RED, "copy " + k + " placed and styled");
        }
        // The expanded copies are independent: erasing one leaves the others.
        int before = shapes(expanded).size();
        Bounds first = shapes(expanded).get(0).bounds();
        V inside = v((first.minX + first.maxX) / 2, (first.minY + first.maxY) / 2);
        ok(shapes(RepeatEdits.erase(expanded, 0, Arrays.asList(inside, inside.add(v(.1, .1))), .5, .001, true)).size() == before - 1, "expanded copies are independent");
        rejects(() -> RepeatEdits.expand(Document.fresh(false)), "expand a manual drawing");
        ok(RepeatEdits.expandedObjects(Document.fresh(false)) == 0, "manual drawing has nothing to expand");

        // Build 038: tessellation projects were removed; an older tessellation file opens as an ordinary drawing that looks the same.
        Document ordinary = Document.fresh(false);
        ok(RepeatEdits.asDrawing(ordinary) == ordinary, "an ordinary drawing opens unchanged");
        try {
            java.io.ByteArrayOutputStream saved = new java.io.ByteArrayOutputStream();
            Codec.write(linked, saved);
            Document legacy = Codec.read(new java.io.ByteArrayInputStream(saved.toByteArray()));
            ok(legacy.repeat, "fixture is a saved tessellation");
            Document opened = RepeatEdits.asDrawing(legacy);
            ok(!opened.repeat && shapes(opened).size() == drawn, "older tessellation opens with every drawn copy: " + drawn);
            for (int k = 0; k < drawn; k++) {
                Bounds want = shapes(expanded).get(k).bounds(), got = shapes(opened).get(k).bounds();
                ok(Math.abs(want.minX - got.minX) < 1e-9 && Math.abs(want.maxY - got.maxY) < 1e-9, "converted copy " + k + " in place");
            }
            java.io.ByteArrayOutputStream again = new java.io.ByteArrayOutputStream();
            Codec.write(opened, again);
            Document reread = Codec.read(new java.io.ByteArrayInputStream(again.toByteArray()));
            ok(!reread.repeat && shapes(reread).size() == drawn, "converted drawing saves and reopens as an ordinary drawing");
        } catch (java.io.IOException e) {
            throw new AssertionError("codec round trip", e);
        }
        List<Shape> many = new ArrayList<>();
        for (int k = 0; k < 1200; k++) many.add(line(5 + k * .02, 5, 5 + k * .02, 6));
        Document huge = tess(many.toArray(new Shape[0]));
        ok(RepeatEdits.expandedObjects(huge) > MAX_DOCUMENT_OBJECTS, "large fixture: " + RepeatEdits.expandedObjects(huge) + " drawn objects");
        try { RepeatEdits.asDrawing(huge); ok(false, "too-large tessellation must not open"); }
        catch (IllegalArgumentException e) { ok(e.getMessage().contains("too large to open as a drawing"), "too-large tessellation is refused with a reason"); }

        // Hidden or locked layers stay protected.
        Document locked = motif.layer(0, motif.layers.get(0).metadata("Artwork", true, true));
        rejects(() -> RepeatEdits.erase(locked, 0, Arrays.asList(v(3, 3), v(4, 4)), 1, .001, true), "locked layer erase");
        rejects(() -> RepeatEdits.fill(locked, 0, v(3, 3), RED, 0), "locked layer fill");
        rejects(() -> RepeatEdits.regionFill(locked, 0, v(3, 3), RED), "locked layer region fill");
        System.out.println("PASS RepeatEditsGate: " + checks + " checks (instance mapping, seam-crossing erase, object erase, fill stacking, region fill on wavy tiles, scissors, knife, alignment on copies, expand, older tessellations open as drawings, layer guards)");
    }
}
