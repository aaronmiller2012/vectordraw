package com.vectordraw.core;

import java.util.*;

/** Stable command identities, labels, primary homes and live prerequisites. No Android or document mutations. */
public final class EditorCommands {
    private EditorCommands() {}
    public enum Id {
        PROJECT("Project","folder","Project"), EDIT("Edit","nodes","Edit"), PRECISION("Precision","ruler","Precision"), EXPORT("Export","export","Export"),
        BRUSHES("Brushes","pen","Toolbar"), BRUSH_SETTINGS("Brush settings","settings","Toolbar / Brushes"), PEN("Bézier","ink","Toolbar"), PEN_OPTIONS("Bézier path","nodes","Toolbar / Bézier"), SELECT("Select","select","Toolbar"), SELECT_NODES("Edit nodes","nodes","Toolbar / Nodes"), NODE_OPTIONS("Nodes","nodes","Toolbar / Nodes"), ERASER_TOOL("Eraser","erase","Toolbar"), ERASER_OPTIONS("Eraser options","settings","Toolbar / Eraser"), FILL_KIND("Fill","fill","Toolbar"), SHAPES("Shapes","shapes","Toolbar"), STENCILS("Stencils","shapes","Toolbar"), PAINT("Color & opacity","fill","Context bar"), APPEARANCE("Appearance","fill","Edit"), PATHS("Paths & geometry","scissors","Edit"),
        BRUSH("Brush width","ruler","Context bar"), COLOR("Color","fill","Context bar"), OPACITY("Opacity","fill","Context bar"), SAMPLE("Eyedropper","photo","Context bar"), OPEN("Finish open","check","Context bar"), CLOSED("Finish closed","circle","Context bar"), STYLE("Stroke & fill","settings","Context bar"), DISCARD("Discard draft","trash","Context bar"), PICK("Select by number","ruler","Context bar"), COORDINATES("Node coordinates","ruler","Context bar"), OBJECT("Object actions","move","Context bar"), CONTOUR("Contour actions","nodes","Context bar"), ERASER("Eraser size","settings","Context bar"), ERASER_KIND("Eraser type","erase","Context bar"), STENCIL("Stencil options","shapes","Toolbar / Stencils & guides"), SNAP("Snap settings","snap","Precision"), TRANSFORM("Transform layer","move","Layers"), MEASURE("Measurements","ruler","Precision"), CLEAR_MEASURE("Clear measure","trash","Precision / Measurements"), ROTATE_VIEW("Rotate view","move","View"), FIT("Fit canvas","rect","View"), RETURN_BRUSH("Return to brush","pen","Context bar"), LAYER("Layer options","layers","Layers"), MOVE_OBJECT("Transform","move","Context bar"), DUPLICATE_OBJECT("Duplicate","plus","Context bar"), CLEAR_SELECTION("Deselect","check","Context bar"), DELETE_OBJECT("Delete","trash","Context bar / Object actions"), TOOLS("Choose tool","pen","Context bar"), SYMMETRY("Symmetry","symmetry","Toolbar / Bézier"), NUDGE("Pinpoint nudge","nudge","Toolbar / Select"), ARRAY("Step & repeat","array","Toolbar / Select"),
        LAYERS("Layers","layers","Layers"), VIEW("View","view","View"), OPTIONS("Options","settings","Active tool"), TOGGLE_SNAP("Snap","snap","Precision"), UNDO("Undo","undo","Workspace"), REDO("Redo","redo","Workspace");
        public final String label,icon,home;
        Id(String label,String icon,String home){this.label=label;this.icon=icon;this.home=home;}
    }
    public static Id contextual(ContextTools.Command command){return Id.valueOf(command.name());}
    public static final class State {
        public final String tool,activeBlock,pickBlock,nodeBlock,objectBlock;
        public final int anchors;
        public final boolean selected,handle,repeat,undo,redo,hasObjects;
        public State(String tool,int anchors,boolean selected,boolean handle,boolean repeat,String activeBlock,String pickBlock,String nodeBlock,String objectBlock,boolean undo,boolean redo,boolean hasObjects){
            this.tool=tool;this.anchors=Math.max(0,anchors);this.selected=selected;this.handle=selected&&handle;this.repeat=repeat;this.activeBlock=activeBlock;this.pickBlock=pickBlock;this.nodeBlock=nodeBlock;this.objectBlock=objectBlock;this.undo=undo;this.redo=redo;this.hasObjects=hasObjects;
        }
    }
    /** Null means available. Re-evaluate immediately before execution, not just when building a menu. */
    public static String unavailable(Id id,State s){
        switch(id){
            case OPEN: case CLOSED:
                if(!"Pen".equals(s.tool))return "Activate Bézier first";
                if(s.anchors<(id==Id.OPEN?2:3))return "Add more anchors first";
                return s.activeBlock;
            case DISCARD:return s.anchors>0?null:"No unfinished path";
            case PICK:if(s.repeat)return "Select repeated artwork on the canvas";if(s.pickBlock!=null)return s.pickBlock;return s.hasObjects?null:"Active layer has no objects";
            case COORDINATES:return s.handle?s.nodeBlock:"Select a node or control handle first";
            case CONTOUR:return s.selected?s.nodeBlock:"Select a contour first";
            case OBJECT:case MOVE_OBJECT:case DUPLICATE_OBJECT:case DELETE_OBJECT:return s.selected?s.objectBlock:"Select an object first";
            case CLEAR_SELECTION:return s.selected?null:"Nothing selected";
            case NUDGE:if(!s.selected)return "Select an object, group or node first";return "Node".equals(s.tool)?s.nodeBlock:s.objectBlock;
            case ARRAY:return s.selected?s.objectBlock:"Select an object first";
            case UNDO:return s.undo?null:"Nothing to undo";
            case REDO:return s.redo?null:"Nothing to redo";
            default:return null;
        }
    }
    /** Compare layout identities separately from live enablement to avoid replacing focused/pressed controls. */
    public static boolean sameSlots(List<ContextTools.Action> a,List<ContextTools.Action> b){
        if(a==null||b==null||a.size()!=b.size())return false;
        for(int i=0;i<a.size();i++)if(a.get(i).command!=b.get(i).command)return false;
        return true;
    }
}
