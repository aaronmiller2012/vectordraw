package com.vectordraw.core;

import java.util.*;

/** Stable command identities, labels, primary homes and live prerequisites. No Android or document mutations. */
public final class EditorCommands {
    private EditorCommands() {}
    public enum Id {
        PROJECT("Project","folder","Project"), DRAW("Draw","pen","Draw"), EDIT("Edit","nodes","Edit"), PRECISION("Precision","ruler","Precision"), EXPORT("Export","export","Export"),
        BRUSHES("Brushes","pen","Draw"), BRUSH_SETTINGS("Brush settings","settings","Draw / Brushes"), PEN("Bézier","ink","Draw"), PEN_OPTIONS("Bézier path","nodes","Draw"), SELECT("Select","select","Edit"), SELECT_NODES("Edit nodes","nodes","Edit / Nodes"), NODE_OPTIONS("Nodes","nodes","Edit"), ERASER_TOOL("Eraser","erase","Draw"), ERASER_OPTIONS("Eraser options","settings","Draw / Erasers"), FILL_KIND("Fill","fill","Draw"), SHAPES("Shapes","shapes","Draw"), STENCILS("Stencils","shapes","Draw"), PAN("Pan","move","View"), PAINT("Color & opacity","fill","Draw"), APPEARANCE("Appearance","fill","Edit"), PATHS("Paths & geometry","scissors","Edit"),
        BRUSH("Brush width","ruler","Draw / Brushes"), COLOR("Color","fill","Draw / Color & opacity"), OPACITY("Opacity","fill","Draw / Color & opacity"), SAMPLE("Eyedropper","photo","Draw / Color & opacity"), OPEN("Finish open","check","Draw / Bézier path"), CLOSED("Finish closed","circle","Draw / Bézier path"), STYLE("Stroke & fill","settings","Draw / Bézier path"), DISCARD("Discard draft","trash","Draw / Bézier path"), PICK("Select by number","ruler","Edit / Nodes or Select"), COORDINATES("Node coordinates","ruler","Edit / Nodes"), OBJECT("Object actions","move","Edit"), CONTOUR("Contour actions","nodes","Edit / Nodes"), ERASER("Eraser size","settings","Draw / Erasers"), ERASER_KIND("Eraser type","erase","Draw / Erasers"), STENCIL("Stencil options","shapes","Draw / Stencils"), SNAP("Snap settings","snap","Precision"), TRANSFORM("Transform layer","move","Layers"), TILE("Tile options","grid","Precision"), MEASURE("Measurements","ruler","Precision"), CLEAR_MEASURE("Clear measure","trash","Precision / Measurements"), ROTATE_VIEW("Rotate view","move","View"), FIT("Fit canvas","rect","View"), RETURN_BRUSH("Return to brush","pen","Draw"), LAYER("Layer options","layers","Layers"), MOVE_OBJECT("Transform","move","Edit / Object actions"), DUPLICATE_OBJECT("Duplicate","plus","Edit / Object actions"), CLEAR_SELECTION("Deselect","check","Edit / Object actions"), DELETE_OBJECT("Delete","trash","Edit / Object actions"), TOOLS("Choose tool","pen","Draw"),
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
            case TILE:return s.repeat?null:"Open a linked tessellation project first";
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
