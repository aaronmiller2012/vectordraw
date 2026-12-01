package com.vectordraw.core;

import java.util.*;

/** UI-independent bounded immutable snapshot history; a new edit invalidates redo. */
public final class EditorHistory {
    private final ArrayDeque<Document> undo = new ArrayDeque<>(), redo = new ArrayDeque<>();
    private final int limit;
    private final long assetBudget, geometryBudget;
    public EditorHistory(int limit, long assetBudget) {
        this(limit,assetBudget,400000);
    }
    /** Conservative sum of logical segments across retained revisions, including current. */
    public EditorHistory(int limit, long assetBudget, long geometryBudget) {
        if (limit < 1 || assetBudget < 0 || geometryBudget < 1) throw new IllegalArgumentException("Invalid history budget");
        this.limit = limit; this.assetBudget = assetBudget; this.geometryBudget=geometryBudget;
    }
    public void record(Document before, Document after) {
        if (before == after) return;
        undo.push(before); redo.clear(); trim(after);
    }
    public Document step(Document current, boolean back) {
        ArrayDeque<Document> from = back ? undo : redo, to = back ? redo : undo;
        if (from.isEmpty()) return current;
        to.push(current); Document next = from.pop(); trim(next); return next;
    }
    public boolean canUndo() { return !undo.isEmpty(); }
    public boolean canRedo() { return !redo.isEmpty(); }
    public void clear() { undo.clear(); redo.clear(); }
    private void trim(Document current) {
        while (undo.size() > limit) undo.removeLast();
        while (redo.size() > limit) redo.removeLast();
        while (!undo.isEmpty() || !redo.isEmpty()) {
            Set<ReferenceImage.Asset> assets = Collections.newSetFromMap(new IdentityHashMap<ReferenceImage.Asset, Boolean>());
            add(assets, current);
            for (Document d : undo) add(assets, d);
            for (Document d : redo) add(assets, d);
            long bytes = 0; for (ReferenceImage.Asset a : assets) bytes += a.size();
            long geometry=weight(current);
            for(Document d:undo)geometry+=weight(d);
            for(Document d:redo)geometry+=weight(d);
            if (bytes <= assetBudget && geometry <= geometryBudget) break;
            if (!undo.isEmpty()) undo.removeLast(); else redo.removeLast();
        }
    }
    private static long weight(Document d){return (long)d.geometrySegments+d.construction.geometrySegments;}
    private static void add(Set<ReferenceImage.Asset> assets, Document d) {
        if (d.reference != null) assets.add(d.reference.asset);
    }
}
