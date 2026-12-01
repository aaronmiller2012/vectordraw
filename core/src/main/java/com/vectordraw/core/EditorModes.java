package com.vectordraw.core;

/** Pure interaction policy used by the canvas and persistent mode strip. */
public final class EditorModes {
    private EditorModes() {}
    public enum Back { CANCEL_GESTURE, CONFIRM_DRAFT, LEAVE_TOOL, SHOW_DOCKS, EXIT }
    public static Back back(boolean gesture, boolean draft, String tool, boolean docksHidden) {
        if (gesture) return Back.CANCEL_GESTURE;
        if (draft) return Back.CONFIRM_DRAFT;
        if (!"Pencil".equals(tool)) return Back.LEAVE_TOOL;
        return docksHidden ? Back.SHOW_DOCKS : Back.EXIT;
    }
    public static boolean fingerPans(String tool, boolean fingerDrawing) {
        if ("Pan".equals(tool)) return true;
        if (fingerDrawing) return false;
        return !("Select".equals(tool) || "Align points".equals(tool) || "Scissors".equals(tool) || "Measure distance".equals(tool) || "Measure angle".equals(tool));
    }
    /** Touch geometry operations must not mutate hidden portions of clipped layers. */
    public static boolean requiresUnclippedLayer(String tool) {
        return "Scissors".equals(tool) || "Knife".equals(tool) || "Region fill".equals(tool) || "Erase".equals(tool) || "Object erase".equals(tool) || "Filled erase".equals(tool);
    }
    public static String label(String tool, Brush.Tip tip) {
        switch (tool) {
            case "Pencil": return tip == Brush.Tip.TECHNICAL ? "Technical pen" : tip.name().substring(0,1)+tip.name().substring(1).toLowerCase(java.util.Locale.ROOT)+" brush";
            case "Pen": return "Bézier path";
            case "Select": return "Select object";
            case "Node": return "Edit contour nodes";
            case "Trace": return "Trace stencil";
            case "Edge": return "Edit linked edges";
            case "Fill": return "Fill object";
            case "Region fill": return "Fill enclosed region";
            case "Erase": return "Trim open strokes";
            case "Object erase": return "Erase objects";
            case "Filled erase": return "Erase filled geometry";
            case "Knife": return "Split filled geometry";
            case "Rect": return "Rectangle";
            default: return tool;
        }
    }
}
