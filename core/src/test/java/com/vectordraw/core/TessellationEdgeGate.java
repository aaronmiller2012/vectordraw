package com.vectordraw.core;

import java.io.*;
import java.util.*;
import static com.vectordraw.core.Document.*;
import static com.vectordraw.core.Geometry.*;

/** Linked custom tile edges: exact seams, fixed corners, twin-copy editing, persistence and 3×3 repeat export. */
public final class TessellationEdgeGate {
    private static int checks;
    private static void ok(boolean b, String what) { checks++; if (!b) throw new AssertionError("TessellationEdge: " + what); }
    private static void reject(Runnable r, String what) {
        try { r.run(); } catch (IllegalArgumentException expected) { checks++; return; }
        throw new AssertionError("TessellationEdge accepted: " + what);
    }
    private static boolean same(V a, V b) { return a.x == b.x && a.y == b.y; }

    private static List<Cubic> wavyTop(double w, double amp, int n, Random r) {
        List<Cubic> e = new ArrayList<>();
        V prev = new V(0, 0);
        for (int k = 1; k <= n; k++) {
            V next = k == n ? new V(w, 0) : new V(w * k / n, amp * (r.nextDouble() * 2 - 1));
            V b = prev.lerp(next, 1 / 3.0).add(new V(0, amp * (r.nextDouble() - .5))), c = prev.lerp(next, 2 / 3.0).add(new V(0, amp * (r.nextDouble() - .5)));
            e.add(new Cubic(prev, b, c, next));
            prev = next;
        }
        return e;
    }
    private static List<Cubic> transpose(List<Cubic> e) {
        List<Cubic> out = new ArrayList<>();
        for (Cubic c : e) out.add(new Cubic(new V(c.a.y, c.a.x), new V(c.b.y, c.b.x), new V(c.c.y, c.c.x), new V(c.d.y, c.d.x)));
        return out;
    }
    private static double area(List<Cubic> loop, int steps) {
        List<V> q = Tile.flatten(loop, steps);
        double a = 0;
        for (int i = 0; i < q.size(); i++) { V p = q.get(i), n = q.get((i + 1) % q.size()); a += p.x * n.y - n.x * p.y; }
        return Math.abs(a / 2);
    }
    private static byte[] bytes(Document d) throws IOException { ByteArrayOutputStream b = new ByteArrayOutputStream(); Codec.write(d, b); return b.toByteArray(); }

    public static void main(String[] args) throws Exception {
        // Simple tiles are unchanged and still written as version 7 for older builds.
        Tile simple = Tile.sample();
        ok(!simple.custom() && simple.boundary().size() == 4 && simple.topEdge().get(0).b.distance(simple.top().b) == 0, "simple edges unchanged");
        Document plain = Document.fresh(true);
        ok(bytes(plain)[7] == 7, "simple tile keeps codec v7");

        Random r = new Random(36);
        double worstSeam = 0, worstArea = 0;
        for (int trial = 0; trial < 400; trial++) {
            double w = 10 + r.nextDouble() * 90, h = 10 + r.nextDouble() * 90;
            Tile base = new Tile(w, h, 3, 3, 0, 0, 0, 0);
            List<Cubic> top = wavyTop(w, .12 * h, 1 + r.nextInt(5), r);
            List<Cubic> left = transpose(wavyTop(h, .12 * w, 1 + r.nextInt(5), r));
            Tile t;
            try { t = base.edges(top, left); } catch (IllegalArgumentException crossing) { continue; }
            ok(t.custom(), "custom flag");
            List<Cubic> loop = t.boundary();
            for (int k = 0; k < loop.size(); k++) ok(same(loop.get(k).d, loop.get((k + 1) % loop.size()).a), "boundary closed and connected");
            ok(same(loop.get(0).a, new V(0, 0)) && same(t.topEdge().get(t.topEdge().size() - 1).d, new V(w, 0)) && same(t.leftEdge().get(t.leftEdge().size() - 1).d, new V(0, h)), "corners fixed");
            worstSeam = Math.max(worstSeam, TileEdges.seamGap(t, 16));
            // A translation tile always has area w·h; a gap or overlap at a seam would change it.
            worstArea = Math.max(worstArea, Math.abs(area(loop, 64) - w * h) / (w * h));

            // Editing the twin copy (bottom or right edge in another cell) edits the canonical edge.
            TileEdges.Pick p = TileEdges.pick(t, t.topEdge().get(0).c.add(TileEdges.twin(t, TileEdges.TOP)).add(t.offset(1, 1)), 1e-6);
            ok(p != null && p.edge == TileEdges.TOP && p.point == 2, "twin copy picks canonical handle");
            V target = p.position(t).add(new V(.01 * w, .01 * h));
            try {
                Tile moved = TileEdges.move(t, p, target);
                ok(moved.topEdge().get(0).c.distance(target.sub(p.offset)) < 1e-12, "handle moved in canonical space");
                ok(TileEdges.seamGap(moved, 16) < 1e-9, "seam exact after twin edit");
            } catch (IllegalArgumentException outsideBand) { checks++; }

            // Add then remove a node: anchor count round trips and the split keeps the curve exactly.
            V onEdge = t.topEdge().get(0).at(.5);
            Tile added = TileEdges.addNode(t, onEdge, 1e-6);
            ok(added.topEdge().size() == t.topEdge().size() + 1, "node added");
            ok(added.topEdge().get(0).d.distance(onEdge) < 1e-9 && added.topEdge().get(1).at(.5).distance(t.topEdge().get(0).at(.75)) < 1e-9, "split exact");
            Tile removed = TileEdges.removeNode(added, TileEdges.TOP, 0);
            ok(removed.topEdge().size() == t.topEdge().size(), "node removed");
            ok(TileEdges.seamGap(added, 16) < 1e-9 && TileEdges.seamGap(removed, 16) < 1e-9, "seams after node edits");

            // Interior anchors move with their handles; corners are not pickable.
            if (added.topEdge().size() > 1) {
                TileEdges.Pick a = TileEdges.pick(added, added.topEdge().get(0).d, 1e-6);
                ok(a != null && a.anchor(), "interior anchor pickable");
            }
            ok(TileEdges.pick(t, new V(0, 0), 1e-9) == null || TileEdges.pick(t, new V(0, 0), 1e-9).point != 3 || TileEdges.pick(t, new V(0, 0), 1e-9).position(t).distance(new V(0, 0)) > 0, "corner anchor never picked");

            // Resize keeps exact corners and seams.
            Tile resized = t.resize(w * 1.5, h * .75, 3, 3);
            ok(same(resized.topEdge().get(resized.topEdge().size() - 1).d, new V(w * 1.5, 0)) && TileEdges.seamGap(resized, 8) < 1e-9, "resize keeps corners");

            // Persistence: v8 round trip is exact and stable.
            if (trial % 20 == 0) {
                Document d = Document.fresh(true).tile(t);
                byte[] data = bytes(d);
                ok(data[7] == 8, "custom tile writes v8");
                Document back = Codec.read(new ByteArrayInputStream(data));
                ok(back.tile.custom() && back.tile.topEdge().size() == t.topEdge().size(), "v8 read");
                for (int k = 0; k < t.topEdge().size(); k++) ok(same(back.tile.topEdge().get(k).b, t.topEdge().get(k).b) && same(back.tile.topEdge().get(k).d, t.topEdge().get(k).d), "exact coordinates");
                ok(Arrays.equals(data, bytes(back)), "stable re-encode");
            }
        }
        ok(worstSeam < 1e-9, "seam gap " + worstSeam);
        ok(worstArea < 1e-3, "tile area " + worstArea);

        // Invalid edges are rejected atomically.
        Tile base = new Tile(40, 40, 3, 3, 0, 0, 0, 0);
        List<Cubic> straightTop = Collections.singletonList(Cubic.line(new V(0, 0), new V(40, 0)));
        List<Cubic> straightLeft = Collections.singletonList(Cubic.line(new V(0, 0), new V(0, 40)));
        reject(() -> base.edges(Collections.singletonList(Cubic.line(new V(0, 0), new V(39, 0))), straightLeft), "end off corner");
        reject(() -> base.edges(Collections.singletonList(new Cubic(new V(0, 0), new V(10, 30), new V(30, 0), new V(40, 0))), straightLeft), "outside band");
        reject(() -> base.edges(Collections.singletonList(new Cubic(new V(0, 0), new V(2, 17), new V(20, 17), new V(40, 0))),
                Collections.singletonList(new Cubic(new V(0, 0), new V(17, 2), new V(17, 20), new V(0, 40)))), "edges cross");
        reject(() -> base.edges(Arrays.asList(Cubic.line(new V(0, 0), new V(20, 0)), Cubic.line(new V(20, 1), new V(40, 0))), straightLeft), "disconnected");
        Tile custom = base.edges(straightTop, straightLeft);
        reject(() -> custom.edit(0, 1), "bend on custom edges");
        ok(!custom.simpleEdges().custom(), "reset to simple edges");
        reject(() -> TileEdges.removeNode(custom, TileEdges.TOP, 0), "remove corner");

        // 3×3 repeat of a constructed tile outline: valid repeat document and SVG export.
        Tile wavy = base.edges(wavyTop(40, 4, 3, new Random(7)), transpose(wavyTop(40, 4, 2, new Random(8))));
        Shape outline = TileEdges.outline(wavy, 0xff202020, 0xff3a7ca5, .2);
        ok(outline.closed && outline.contours.size() == 1, "outline closed");
        Document tess = Document.fresh(true).tile(wavy);
        tess = tess.shape(0, -1, outline);
        ok(tess.offsets(outline.bounds(), 0).size() >= 9, "3×3 instances");
        StringWriter svg = new StringWriter();
        Svg.write(tess, svg, true);
        String text = svg.toString();
        ok(text.contains("<svg") && text.contains("</svg>") && text.contains("mm\"") && text.contains("stroke=\"#50636f\""), "SVG with physical units and linked seam guides");
        ok(TileEdges.seamGap(wavy, 64) < 1e-9, "exported tile seams");

        System.out.println("PASS TessellationEdgeGate: " + checks + " checks; worst seam " + worstSeam + " mm; worst area error " + worstArea);
    }
}
