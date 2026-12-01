package com.vectordraw.core;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Pure contextual command policy. Commands route to existing guarded editor handlers. */
public final class ContextTools {
    private ContextTools() {}
    public enum Command {
        BRUSH("Brush width"), COLOR("Color"), OPACITY("Opacity"), SAMPLE("Eyedropper"),
        OPEN("Finish open"), CLOSED("Finish closed"),
        STYLE("Stroke & fill"), DISCARD("Discard draft"),
        PICK("Select by number"), COORDINATES("Node coordinates"), OBJECT("Object actions"), CONTOUR("Contour actions"),
        ERASER("Eraser size"), ERASER_KIND("Eraser type"), FILL_KIND("Fill type"),
        STENCIL("Stencil options"), SNAP("Snap settings"),
        TRANSFORM("Transform options"), TILE("Tile options"), MEASURE("Measure options"), CLEAR_MEASURE("Clear measure"),
        ROTATE_VIEW("Rotate view"), FIT("Fit canvas"), RETURN_BRUSH("Return to brush"),
        LAYER("Layer options"), MOVE_OBJECT("Transform"), DUPLICATE_OBJECT("Duplicate"), CLEAR_SELECTION("Deselect"), SELECT_NODES("Edit nodes"), TOOLS("Choose tool");
        public final String label;
        Command(String label){this.label=label;}
    }
    public static final class Action {
        public final Command command;
        public final boolean enabled;
        public Action(Command command,boolean enabled){this.command=command;this.enabled=enabled;}
        @Override public boolean equals(Object o){return o instanceof Action&&((Action)o).command==command&&((Action)o).enabled==enabled;}
        @Override public int hashCode(){return 31*command.hashCode()+(enabled?1:0);}
    }
    private static Action a(Command c){return new Action(c,true);}
    private static Action a(Command c,boolean enabled){return new Action(c,enabled);}
    private static List<Action> list(Action... actions){return Collections.unmodifiableList(Arrays.asList(actions));}
    /** Selected handle implies a valid selected contour; negative anchor counts are treated as zero. */
    public static List<Action> actions(String tool,int anchors,boolean selected,boolean handle,boolean blocked,boolean repeat){
        if(tool==null)tool="";
        switch(tool){
            case "Pencil": return list(a(Command.BRUSH),a(Command.COLOR),a(Command.OPACITY));
            case "Pen": return list(a(Command.OPEN,anchors>=2&&!blocked),a(Command.CLOSED,anchors>=3&&!blocked),a(Command.STYLE),a(Command.DISCARD,anchors>0));
            case "Select": return selected?list(a(Command.MOVE_OBJECT,!blocked),a(Command.DUPLICATE_OBJECT,!blocked),a(Command.OBJECT,!blocked),a(Command.CLEAR_SELECTION)):list(a(Command.PICK,!repeat),a(Command.SELECT_NODES));
            case "Node": return selected?list(a(Command.COORDINATES,handle),a(Command.OBJECT),a(Command.CONTOUR)):list(a(Command.PICK,!repeat),a(Command.TOOLS));
            case "Erase": case "Object erase": case "Filled erase": return list(a(Command.ERASER),a(Command.ERASER_KIND));
            case "Fill": case "Region fill": return list(a(Command.COLOR),a(Command.FILL_KIND));
            case "Line": case "Rect": case "Ellipse": return list(a(Command.STYLE),a(Command.COLOR),a(Command.SNAP));
            case "Trace": return list(a(Command.STENCIL),a(Command.COLOR),a(Command.STYLE));
            case "Edge": return list(a(Command.TILE,repeat),a(Command.SNAP));
            case "Move layer": return list(a(Command.TRANSFORM),a(Command.LAYER));
            case "Align points": return list(a(Command.RETURN_BRUSH));
            case "Measure distance": case "Measure angle": return list(a(Command.MEASURE),a(Command.CLEAR_MEASURE));
            case "Pan": return list(a(Command.FIT),a(Command.ROTATE_VIEW),a(Command.RETURN_BRUSH));
            case "Sample": return list(a(Command.COLOR),a(Command.RETURN_BRUSH));
            case "Knife": case "Scissors": return list(a(Command.SNAP),a(Command.RETURN_BRUSH));
            default: return list(a(Command.TOOLS));
        }
    }
    /** Brush rail settings should not imply that an eraser or node editor uses brush pressure. */
    public static boolean paintControls(String tool){return "Pencil".equals(tool)||"Pen".equals(tool)||"Line".equals(tool)||"Rect".equals(tool)||"Ellipse".equals(tool)||"Trace".equals(tool)||"Fill".equals(tool)||"Region fill".equals(tool)||"Sample".equals(tool);}
    public static String instruction(String tool,int anchors,boolean selected,boolean handle){
        if("Pen".equals(tool))return anchors==0?"Tap to place an anchor; drag for a curve":anchors==1?"1 anchor · add another to finish":anchors==2?"2 anchors · finish open or add another to close":anchors+" anchors · finish open or closed";
        if("Select".equals(tool))return selected?"Drag selected object · transform or duplicate":"Tap visible artwork to select an object";
        if("Node".equals(tool))return !selected?"Tap a path or node to select it":handle?"Drag the handle or enter exact coordinates":"Tap a node or choose an object action";
        if("Sample".equals(tool))return "Tap artwork to sample its color";
        if("Pan".equals(tool))return "Drag to pan · pinch to zoom";
        return "";
    }
}
