package com.vectordraw.core;

import java.util.*;
import static com.vectordraw.core.Document.*;
import static com.vectordraw.core.Geometry.*;

/**
 * Node editing for linked tile edges. Every visible copy of an edge (any cell, and the translated twin on the
 * opposite side of a cell) edits the same canonical path, so the opposite edge always follows exactly.
 * Corner anchors are fixed; interior anchors and all Bézier handles are editable. Invalid edits throw and
 * leave the tile unchanged.
 */
public final class TileEdges {
    private TileEdges() {}
    public static final int TOP = 0, LEFT = 1;

    /** An editable point on canonical edge {@code edge}: handle (point 1 or 2) or interior anchor (point 3). */
    public static final class Pick {
        public final int edge, segment, point;
        /** Translation from canonical tile space to the touched copy. */
        public final V offset;
        Pick(int edge, int segment, int point, V offset) { this.edge = edge; this.segment = segment; this.point = point; this.offset = offset; }
        public boolean anchor() { return point == 3; }
        public V position(Tile t) { return point(path(t, edge).get(segment), point).add(offset); }
    }

    public static List<Cubic> path(Tile t, int edge) { return edge == TOP ? t.topEdge() : t.leftEdge(); }

    /** Translation from a canonical edge to its linked twin on the opposite side of the cell. */
    public static V twin(Tile t, int edge) { return edge == TOP ? new V(0, t.h) : new V(t.w, 0); }

    static V point(Cubic c, int k) { return k == 0 ? c.a : k == 1 ? c.b : k == 2 ? c.c : c.d; }

    /** Offsets of every edge copy near {@code p}: the 3×3 neighbouring cells, each with canonical and twin copies. */
    static List<V[]> copies(Tile t, V p) {
        List<V[]> out = new ArrayList<>();
        V cell = t.cellOrigin(p);
        for (int dj = -1; dj <= 1; dj++) for (int di = -1; di <= 1; di++) {
            V o = cell.add(new V(di * t.w, dj * t.h));
            for (int edge = TOP; edge <= LEFT; edge++) {
                out.add(new V[]{o, new V(edge, 0)});
                out.add(new V[]{o.add(twin(t, edge)), new V(edge, 0)});
            }
        }
        return out;
    }

    /** Nearest editable point within {@code radius}; anchors win ties over handles. Null when nothing is close. */
    public static Pick pick(Tile t, V p, double radius) {
        Pick best = null;
        double dist = radius;
        for (V[] copy : copies(t, p)) {
            int edge = (int) copy[1].x;
            List<Cubic> e = path(t, edge);
            for (int s = 0; s < e.size(); s++) for (int k = 3; k >= 1; k--) {
                if (k == 3 && s == e.size() - 1) continue;
                double d = point(e.get(s), k).add(copy[0]).distance(p);
                if (d < dist - 1e-12 || (best == null && d <= dist)) { dist = d; best = new Pick(edge, s, k, copy[0]); }
            }
        }
        return best;
    }

    /** Move a picked point to {@code target} (in the touched copy's coordinates). Anchors carry their handles. */
    public static Tile move(Tile t, Pick pick, V target) {
        V local = target.sub(pick.offset);
        List<Cubic> e = new ArrayList<>(path(t, pick.edge));
        Cubic c = e.get(pick.segment);
        if (pick.point == 3) {
            Cubic next = e.get(pick.segment + 1);
            V delta = local.sub(c.d);
            e.set(pick.segment, new Cubic(c.a, c.b, c.c.add(delta), local));
            e.set(pick.segment + 1, new Cubic(local, next.b.add(delta), next.c, next.d));
        } else if (pick.point == 1) e.set(pick.segment, new Cubic(c.a, local, c.c, c.d));
        else if (pick.point == 2) e.set(pick.segment, new Cubic(c.a, c.b, local, c.d));
        else throw new IllegalArgumentException("Corner anchors are fixed");
        return replace(t, pick.edge, e);
    }

    static Tile replace(Tile t, int edge, List<Cubic> e) {
        return edge == TOP ? t.edges(e, t.leftEdge()) : t.edges(t.topEdge(), e);
    }

    /** Insert an anchor where {@code p} meets any copy of an edge; null when no edge is within {@code radius}. */
    public static Tile addNode(Tile t, V p, double radius) {
        int bestEdge = -1, bestSegment = -1;
        double bestT = 0, dist = radius;
        for (V[] copy : copies(t, p)) {
            int edge = (int) copy[1].x;
            List<Cubic> e = path(t, edge);
            for (int s = 0; s < e.size(); s++) {
                double u = CurveMath.nearest(e.get(s).shift(copy[0]), p);
                double d = e.get(s).shift(copy[0]).at(u).distance(p);
                if (d <= dist) { dist = d; bestEdge = edge; bestSegment = s; bestT = u; }
            }
        }
        if (bestEdge < 0) return null;
        if (bestT < .02 || bestT > .98) throw new IllegalArgumentException("Too close to an existing node");
        List<Cubic> e = new ArrayList<>(path(t, bestEdge));
        if (e.size() >= Tile.MAX_EDGE_SEGMENTS) throw new IllegalArgumentException("Edge node limit reached");
        Cubic[] halves = PathEditing.split(e.get(bestSegment), bestT);
        e.set(bestSegment, halves[0]);
        e.add(bestSegment + 1, halves[1]);
        return replace(t, bestEdge, e);
    }

    /** Remove an interior anchor, keeping the outer handles of its neighbouring segments. */
    public static Tile removeNode(Tile t, int edge, int segment) {
        List<Cubic> e = new ArrayList<>(path(t, edge));
        if (segment < 0 || segment >= e.size() - 1) throw new IllegalArgumentException("Corner anchors cannot be removed");
        Cubic a = e.get(segment), b = e.get(segment + 1);
        e.set(segment, new Cubic(a.a, a.b, b.c, b.d));
        e.remove(segment + 1);
        return replace(t, edge, e);
    }

    /** Make an interior anchor smooth: both handles collinear through it, keeping their lengths. */
    public static Tile smoothNode(Tile t, int edge, int segment) {
        List<Cubic> e = new ArrayList<>(path(t, edge));
        if (segment < 0 || segment >= e.size() - 1) throw new IllegalArgumentException("Corner anchors are fixed");
        Cubic a = e.get(segment), b = e.get(segment + 1);
        V p = a.d, dir = b.b.sub(a.c);
        double len = dir.distance(new V(0, 0));
        if (len < 1e-9) { dir = b.d.sub(a.a); len = dir.distance(new V(0, 0)); }
        if (len < 1e-9) throw new IllegalArgumentException("Node has no direction to smooth");
        V u = dir.mul(1 / len);
        double in = Math.max(a.c.distance(p), 1e-3), out = Math.max(b.b.distance(p), 1e-3);
        e.set(segment, new Cubic(a.a, a.b, p.sub(u.mul(in)), p));
        e.set(segment + 1, new Cubic(p, p.add(u.mul(out)), b.c, b.d));
        return replace(t, edge, e);
    }

    /** The tile boundary as one closed object, for use as artwork or a fill region. */
    public static Shape outline(Tile t, int stroke, int fill, double width) {
        return new Shape(Collections.singletonList(new Contour(t.boundary(), true)), FillRule.NON_ZERO, stroke, fill, width);
    }

    /** Largest distance between an edge and its translated twin as both are rendered in a cols×rows repeat. */
    public static double seamGap(Tile t, int samples) {
        double worst = 0;
        for (int j = 0; j < t.rows; j++) for (int i = 0; i < t.cols; i++) {
            V here = t.offset(i, j);
            for (int edge = TOP; edge <= LEFT; edge++) {
                V neighbour = edge == TOP ? t.offset(i, j + 1) : t.offset(i + 1, j);
                for (Cubic c : path(t, edge)) for (int k = 0; k <= samples; k++) {
                    double u = k / (double) samples;
                    V shared = c.shift(neighbour).at(u), twin = c.shift(twin(t, edge)).shift(here).at(u);
                    worst = Math.max(worst, shared.distance(twin));
                }
            }
        }
        return worst;
    }
}
