package com.vectordraw.core;

import java.util.*;
import static com.vectordraw.core.Document.*;
import static com.vectordraw.core.Geometry.*;

/**
 * Touch and sweep edits in a linked repeat.
 *
 * <p>Repeat artwork is stored once, in source-tile coordinates, and drawn at every instance offset {@code i*a + j*b}. A touch
 * at document point p can land on any drawn instance whose copy reaches p. The edit is therefore applied to the source once per
 * such instance, with its input moved into source coordinates by that instance's offset: editing any copy edits the source, and
 * every copy follows. In a manual drawing the only offset is zero, so each method reduces to the plain edit.
 *
 * <p>Index-based operations (Pathfinder operands, compound paths, contour release, exact scissors, offset) need no mapping:
 * they already address stored source geometry.
 */
public final class RepeatEdits {
    private RepeatEdits() {}
    private static final List<V> ZERO = Collections.singletonList(new V(0, 0));
    /** More instances than this means the gesture spans most of a large repeat; reject rather than run an unbounded edit. */
    static final int MAX_INSTANCES = 256;

    /** A shape in the active layer and the instance offset at which it was hit. */
    public static final class Target {
        public final int shape;
        public final V offset;
        Target(int shape, V offset) { this.shape = shape; this.offset = offset; }
    }

    public static Bounds around(List<V> points, double pad) {
        Bounds b = new Bounds();
        for (V p : points) b.add(p);
        b.minX -= pad; b.minY -= pad; b.maxX += pad; b.maxY += pad;
        return b;
    }

    public static List<V> shift(List<V> points, V offset) {
        List<V> q = new ArrayList<>(points.size());
        for (V p : points) q.add(p.sub(offset));
        return q;
    }

    /** Painted extent of a layer: control hulls grown by half the stroke width of stroked paths. */
    static Bounds painted(Layer l) {
        Bounds art = new Bounds();
        for (Shape s : l.shapes) {
            Bounds b = s.bounds();
            double w = (s.stroke >>> 24) != 0 ? s.width / 2 : 0;
            art.add(new V(b.minX - w, b.minY - w));
            art.add(new V(b.maxX + w, b.maxY + w));
        }
        return art;
    }

    private static boolean overlaps(Bounds a, Bounds b) {
        return a.minX <= b.maxX && a.maxX >= b.minX && a.minY <= b.maxY && a.maxY >= b.minY;
    }

    private static Bounds shifted(Bounds b, V o) {
        Bounds q = new Bounds();
        q.minX = b.minX + o.x; q.maxX = b.maxX + o.x; q.minY = b.minY + o.y; q.maxY = b.maxY + o.y;
        return q;
    }

    /**
     * Offsets of the drawn instances whose copy of layer li reaches region. The instance whose cell contains the region's centre
     * comes first, then the rest by lattice distance, so an edit that takes one target prefers the copy that was touched.
     */
    public static List<V> instances(Document d, int li, Bounds region) {
        if (!d.repeat) return ZERO;
        if (!(region.minX <= region.maxX && region.minY <= region.maxY)) return Collections.emptyList();
        Bounds art = painted(d.layers.get(li));
        if (!(art.minX <= art.maxX && art.minY <= art.maxY)) return Collections.emptyList();
        Tile t = d.tile;
        long i0 = (long) Math.ceil((region.minX - art.maxX) / t.w), i1 = (long) Math.floor((region.maxX - art.minX) / t.w);
        long j0 = (long) Math.ceil((region.minY - art.maxY) / t.h), j1 = (long) Math.floor((region.maxY - art.minY) / t.h);
        if (i1 < i0 || j1 < j0) return Collections.emptyList();
        if ((i1 - i0 + 1) * (double) (j1 - j0 + 1) > MAX_INSTANCES)
            throw new IllegalArgumentException("Edit reaches too many repeat instances; zoom in or shorten the gesture");
        Bounds page = new Bounds();
        page.add(new V(d.x(), d.y()));
        page.add(new V(d.x() + d.width(), d.y() + d.height()));
        V touched = t.cellOrigin(new V((region.minX + region.maxX) / 2, (region.minY + region.maxY) / 2));
        List<V> out = new ArrayList<>();
        for (long j = j0; j <= j1; j++)
            for (long i = i0; i <= i1; i++) {
                V o = t.offset(i, j);
                Bounds copy = shifted(art, o);
                // Only copies that are drawn (meet the artboard) can be touched.
                if (overlaps(copy, region) && overlaps(copy, page)) out.add(o);
            }
        out.sort(Comparator.comparingDouble(o -> o.distance(touched)));
        return out;
    }

    /** Index of the first shape that differs by identity, or -1. */
    private static int changed(Layer before, Layer after) {
        int n = Math.min(before.shapes.size(), after.shapes.size());
        for (int i = 0; i < n; i++) if (before.shapes.get(i) != after.shapes.get(i)) return i;
        return before.shapes.size() == after.shapes.size() ? -1 : n;
    }

    /** Segment or whole-object erase along a document-space sweep, applied in every instance the sweep reaches. */
    public static Document erase(Document d, int li, List<V> sweep, double radius, double tolerance, boolean whole) {
        if (!d.repeat) return ManualEdit.erase(d, li, sweep, radius, tolerance, whole);
        PathEditing.editable(d, li);
        if (!Double.isFinite(radius) || radius <= 0) throw new IllegalArgumentException("Invalid eraser size");
        Document out = d;
        for (V o : instances(d, li, around(sweep, radius))) out = ManualEdit.erase(out, li, shift(sweep, o), radius, tolerance, whole);
        return out;
    }

    /**
     * Fill the closed object under p. Copies are painted shape by shape, so the visible object is the highest shape index that
     * contains p in any instance. Returns d unchanged when no closed outline is under p.
     */
    public static Document fill(Document d, int li, V p, int color, double closure) {
        if (!d.repeat) return ManualEdit.fill(d, li, p, color, closure);
        PathEditing.editable(d, li);
        Document best = d;
        int top = -1;
        for (V o : instances(d, li, around(Collections.singletonList(p), 0))) {
            Document r = ManualEdit.fill(d, li, p.sub(o), color, closure);
            if (r == d) continue;
            int k = changed(d.layers.get(li), r.layers.get(li));
            if (k > top) { top = k; best = r; }
        }
        return best;
    }

    /** One boundary curve, kept once however many copies share it, with its stroke-padded bounds. */
    private static final class Curve {
        final Shape shape; final Bounds bounds;
        Curve(Cubic k, Shape owner) {
            shape = new Shape(Collections.singletonList(k), false, owner.stroke, 0, owner.width);
            bounds = shape.bounds(); double w = owner.width / 2; bounds.minX -= w; bounds.minY -= w; bounds.maxX += w; bounds.maxY += w;
        }
    }

    /** Whether curve c passes through the interior of the face whose flattened contours are rim (even-odd, holes excluded). */
    private static boolean reaches(Curve c, List<List<V>> rim) {
        for (List<V> line : PrecisionEdit.flatten(c.shape, PrecisionEdit.FLATNESS)) {
            for (V p : line) if (interior(rim, p)) return true;
            for (int i = 1; i < line.size(); i++) {
                V a = line.get(i - 1), b = line.get(i);
                if (interior(rim, a.lerp(b, .5))) return true;
                for (List<V> q : rim) for (int k = 0; k < q.size(); k++) if (crosses(a, b, q.get(k), q.get((k + 1) % q.size()))) return true;
            }
        }
        return false;
    }

    private static final double RIM = 1e-6;

    /** Strictly inside the face: odd crossing count and farther than RIM from every contour segment. */
    private static boolean interior(List<List<V>> rim, V p) {
        boolean in = false;
        for (List<V> q : rim)
            for (int i = 0, j = q.size() - 1; i < q.size(); j = i++) {
                V a = q.get(i), b = q.get(j);
                if (near(p, a, b)) return false;
                if ((a.y > p.y) != (b.y > p.y) && p.x < (b.x - a.x) * (p.y - a.y) / (b.y - a.y) + a.x) in = !in;
            }
        return in;
    }

    private static boolean near(V p, V a, V b) {
        V ab = b.sub(a), ap = p.sub(a);
        double len = ab.x * ab.x + ab.y * ab.y, u = len == 0 ? 0 : Math.max(0, Math.min(1, (ap.x * ab.x + ap.y * ab.y) / len));
        return p.distance(a.lerp(b, u)) <= RIM;
    }

    /** Proper crossing: each segment's endpoints lie strictly on opposite sides of the other. Touching is not a crossing. */
    private static boolean crosses(V a, V b, V c, V d) {
        return side(a, b, c) * side(a, b, d) < 0 && side(c, d, a) * side(c, d, b) < 0;
    }

    private static int side(V a, V b, V p) {
        double z = (b.x - a.x) * (p.y - a.y) - (b.y - a.y) * (p.x - a.x);
        return z > RIM * a.distance(b) ? 1 : z < -RIM * a.distance(b) ? -1 : 0;
    }

    private static boolean contains(Bounds b, V p) { return p.x >= b.minX && p.x <= b.maxX && p.y >= b.minY && p.y <= b.maxY; }

    private static String key(V a, V b, V c, V d) {
        return Math.round(a.x * 1e6) + "," + Math.round(a.y * 1e6) + ";" + Math.round(b.x * 1e6) + "," + Math.round(b.y * 1e6) + ";"
                + Math.round(c.x * 1e6) + "," + Math.round(c.y * 1e6) + ";" + Math.round(d.x * 1e6) + "," + Math.round(d.y * 1e6);
    }

    private static List<Shape> shapes(List<Curve> curves) { List<Shape> q = new ArrayList<>(); for (Curve c : curves) q.add(c.shape); return q; }

    /**
     * Region fill in the cell under p.
     *
     * <p>Boundaries are the layer's stroked paths copied into that cell and its eight neighbours, so a region closed by artwork
     * from a neighbouring copy is found. Adjacent copies of a seam path (a tile outline, or a motif drawn along an edge) coincide
     * curve for curve, and RegionFill rejects overlapping boundaries, so each curve is kept once in either direction. Curves are
     * added only while one could reach the face found so far: a curve whose bounds miss the face cannot cut it, and adding curves
     * only shrinks the face, so the result equals the face of the full neighbourhood. The face is stored in source coordinates of
     * p's cell and repeats with the tile. A region reaching beyond the 3 x 3 neighbourhood is reported open, not closed at its edge.
     */
    public static Document regionFill(Document d, int li, V p, int color) {
        if (!d.repeat) return RegionFill.fill(d, li, p, color);
        Layer l = PathEditing.editable(d, li);
        Tile t = d.tile;
        V cell = t.cellOrigin(p), seed = p.sub(cell);
        Bounds near = new Bounds();
        near.add(new V(-t.w, -t.h));
        near.add(new V(2 * t.w, 2 * t.h));
        Map<String, Curve> unique = new LinkedHashMap<>();
        List<Curve> used = new ArrayList<>();
        for (Shape s : l.shapes) {
            if ((s.stroke >>> 24) == 0) continue;
            Bounds b = s.bounds();
            long i0 = (long) Math.ceil((near.minX - b.maxX) / t.w), i1 = (long) Math.floor((near.maxX - b.minX) / t.w);
            long j0 = (long) Math.ceil((near.minY - b.maxY) / t.h), j1 = (long) Math.floor((near.maxY - b.minY) / t.h);
            if ((i1 - i0 + 1) * (double) (j1 - j0 + 1) > 64) throw new IllegalArgumentException("Boundary path is too large for region fill in a repeat");
            for (long j = j0; j <= j1; j++)
                for (long i = i0; i <= i1; i++) {
                    Shape copy = s.shift(t.offset(i, j));
                    Bounds cb = copy.bounds();
                    double w = s.width / 2;
                    boolean seeded = seed.x >= cb.minX - w && seed.x <= cb.maxX + w && seed.y >= cb.minY - w && seed.y <= cb.maxY + w;
                    for (Cubic k : copy.edges()) {
                        String fwd = key(k.a, k.b, k.c, k.d), rev = key(k.d, k.c, k.b, k.a);
                        Curve c = unique.get(fwd);
                        if (c == null) c = unique.get(rev);
                        if (c == null) {
                            if (unique.size() >= 4096) throw new IllegalArgumentException("Too many boundary curves near this region");
                            c = new Curve(k, s);
                            unique.put(fwd, c);
                        }
                        if (seeded && !used.contains(c)) used.add(c);
                    }
                }
        }
        List<Curve> rest = new ArrayList<>(unique.values());
        rest.removeAll(used);
        // Grow the boundary set in two ways until the face around the seed stops changing. While no closed region surrounds the
        // seed, widen a search box around it. Once one does, add only the curves that reach into that face: a curve wholly outside
        // a face cannot change it, so curves elsewhere in the neighbourhood never count against RegionFill's edge budget.
        double half = Math.max(t.w, t.h) / 8;
        Shape face = null;
        boolean open = used.isEmpty();
        for (int round = 0; round < 48 && face == null; round++) {
            if (open) {
                Bounds box = new Bounds();
                box.add(seed.sub(new V(half, half)));
                box.add(seed.add(new V(half, half)));
                List<Curve> reach = new ArrayList<>();
                for (Curve c : rest) if (overlaps(c.bounds, box)) reach.add(c);
                boolean whole = box.minX <= near.minX && box.minY <= near.minY && box.maxX >= near.maxX && box.maxY >= near.maxY;
                half *= 2;
                if (reach.isEmpty()) { if (whole) throw new IllegalArgumentException(RegionFill.OPEN); continue; }
                used.addAll(reach); rest.removeAll(reach);
            }
            Shape found;
            try { found = RegionFill.at(shapes(used), seed, color); open = false; }
            catch (IllegalArgumentException e) {
                if (!RegionFill.OPEN.equals(e.getMessage()) || rest.isEmpty()) throw e;
                open = true;
                continue;
            }
            List<List<V>> rim = PrecisionEdit.flatten(found, PrecisionEdit.FLATNESS);
            Bounds fb = found.bounds();
            List<Curve> reach = new ArrayList<>();
            for (Curve c : rest) if (overlaps(c.bounds, fb) && reaches(c, rim)) reach.add(c);
            if (reach.isEmpty()) face = found;
            else { used.addAll(reach); rest.removeAll(reach); }
        }
        if (face == null) throw new IllegalArgumentException("Region fill did not settle; isolate fewer paths");
        List<Shape> q = new ArrayList<>(l.shapes);
        int insert = 0;
        while (insert < q.size() && (q.get(insert).stroke >>> 24) == 0) insert++;
        q.add(insert, face);
        return d.layer(li, l.shapes(q));
    }

    /**
     * Scissors: cut the unfilled outline or open stroke nearest p, within tol, in whichever instance it is nearest.
     * Returns null when no eligible path is within tol.
     */
    public static Document scissors(Document d, int li, V p, double tol) {
        Layer l = PathEditing.editable(d, li);
        double best = tol, u = 0;
        int index = -1, contour = -1, budget = 0;
        for (V o : instances(d, li, around(Collections.singletonList(p), tol))) {
            V q = p.sub(o);
            for (int i = l.shapes.size() - 1; i >= 0; i--) {
                Shape s = l.shapes.get(i);
                if ((s.stroke >>> 24) == 0 || s.closed && (s.fill >>> 24) != 0) continue;
                Bounds b = s.bounds();
                if (q.x < b.minX - tol || q.x > b.maxX + tol || q.y < b.minY - tol || q.y > b.maxY + tol) continue;
                budget += s.segmentCount;
                if (budget > 2000) throw new IllegalArgumentException("Zoom in or use exact scissors for complex artwork");
                for (int j = 0; j < s.contours.size(); j++) {
                    Shape part = new Shape(Collections.singletonList(s.contours.get(j)), s.fillRule, s.stroke, 0, s.width);
                    Outline ol = Outline.custom(part);
                    double at = ol.nearest(q), distance = ol.point(at).distance(q);
                    if (distance < best) { best = distance; index = i; contour = j; u = at; }
                }
            }
        }
        return index < 0 ? null : ContourEditing.cut(d, li, index, contour, u);
    }

    /** Topmost closed fill-only object containing p in any instance, for the knife; null when none. */
    public static Target fillOnlyAt(Document d, int li, V p) {
        Layer l = PathEditing.editable(d, li);
        List<V> offsets = instances(d, li, around(Collections.singletonList(p), 0));
        for (int j = l.shapes.size() - 1; j >= 0; j--) {
            Shape sh = l.shapes.get(j);
            if (!sh.closed || (sh.fill >>> 24) == 0 || (sh.stroke >>> 24) != 0) continue;
            for (V o : offsets) if (ManualEdit.contains(sh, p.sub(o))) return new Target(j, o);
        }
        return null;
    }

    /** An anchor picked on a drawn copy: its document position and the copy's offset. */
    public static final class Anchor {
        public final V point, offset;
        Anchor(V point, V offset) { this.point = point; this.offset = offset; }
    }

    /** Nearest anchor of layer li's artwork to p, within radius, on any drawn copy; null when none. */
    public static Anchor anchor(Document d, int li, V p, double radius) {
        Anchor best = null;
        double distance = radius;
        for (V o : instances(d, li, around(Collections.singletonList(p), radius))) {
            V q = PointPicking.anchors(p.sub(o), d.layers.get(li).shapes, radius);
            if (q == null) continue;
            V world = q.add(o);
            double k = world.distance(p);
            if (best == null || k < distance) { best = new Anchor(world, o); distance = k; }
        }
        return best;
    }

    /** Nearest anchor on the copy at the given offset only, so two picked points belong to one copy; null when none. */
    public static Anchor anchorOn(Document d, int li, V p, double radius, V offset) {
        V q = PointPicking.anchors(p.sub(offset), d.layers.get(li).shapes, radius);
        return q == null ? null : new Anchor(q.add(offset), offset);
    }

    /** Objects and page of {@link #expand}, without building it, for the confirmation message. */
    public static int expandedObjects(Document d) {
        if (!d.repeat) return 0;
        long total = 0;
        for (Layer l : d.layers) for (Shape s : l.shapes) total += d.offsets(s.bounds(), s.width / 2).size();
        return (int) Math.min(Integer.MAX_VALUE, total);
    }

    /**
     * Expand a linked repeat into a manual drawing of the same page. Every drawn copy becomes an independent object, in the
     * renderer's and exporters' enumeration and paint order (shape by shape, then copy), translated so the page starts at the
     * origin. Layer names, visibility, locks, opacity, blend, folders and clips are kept; clips are moved with the page.
     * Construction guides and the tile definition are not carried over; undo restores the linked repeat.
     */
    /**
     * Build 038 removed tessellation projects. An older tessellation file opens as an ordinary drawing that looks the same:
     * every drawn copy becomes an independent object. Drawings that are not tessellations are returned unchanged.
     */
    public static Document asDrawing(Document d) {
        return d.repeat ? expand(d) : d;
    }

    public static Document expand(Document d) {
        if (!d.repeat) throw new IllegalStateException("Not a tessellation");
        if (d.width() > 5000 || d.height() > 5000) throw new IllegalArgumentException("This tessellation is too large to open as a drawing: its page exceeds 5000 mm");
        int total = expandedObjects(d);
        if (total > MAX_DOCUMENT_OBJECTS) throw new IllegalArgumentException("This tessellation is too large to open as a drawing: " + total + " objects (limit " + MAX_DOCUMENT_OBJECTS + ")");
        V origin = new V(d.x(), d.y());
        List<Layer> layers = new ArrayList<>();
        for (Layer l : d.layers) {
            List<Shape> out = new ArrayList<>();
            for (Shape s : l.shapes) for (V o : d.offsets(s.bounds(), s.width / 2)) out.add(s.shift(o.sub(origin)));
            layers.add(new Layer(l.name, l.visible, l.locked, out, l.opacity, l.blend, l.groups, l.clip == null ? null : l.clip.shift(origin.mul(-1))));
        }
        return new Document(Tile.sample(), false, layers, d.width(), d.height(), null);
    }
}
