package com.vectordraw.core;

/** Pure sizing and active tool-group policy for the compact drawing workspace. */
public final class WorkspaceLayout {
    private WorkspaceLayout() {}
    private static float font(float scale){return Float.isNaN(scale)||scale<=0?1:Math.min(scale,3);}
    public static int railWidth(float scale){return Math.round(Math.max(54,Math.min(100,54*font(scale))));}
    /** Keep half the workspace for artwork where screen width permits. */
    public static int layerDockWidth(int width,float scale){int base=width>=600?104:76;
        return Math.max(48,Math.min(Math.min(114,Math.round(base*Math.min(font(scale),1.5f))),Math.max(48,width/2-railWidth(scale))));}
    public static int topColumns(int width,float scale){return width>=350*font(scale)?5:3;}
    public static int globalColumns(int width,float scale){return width>=350*font(scale)?6:3;}
    public static int contextColumns(int width,float scale,int actions){return Math.max(1,Math.min(actions,width>=360*font(scale)?4:width>=270*font(scale)?3:2));}
    public static int drawerColumns(int width,float scale){return width>=360*font(scale)?3:2;}
    /**
     * Rail highlight policy. The 039 rail groups tools under four hold-to-choose buttons (Bézier, Select, Eraser, Fill); a tool
     * lights exactly one of them. Nodes, Shapes, Stencils and Pan remain valid single-tool labels for older rail layouts.
     */
    public static boolean activeRail(String tool,String label){
        if(tool==null||label==null)return false;
        switch(label){
            case "Bézier":return tool.equals("Pen")||tool.equals("Line")||tool.equals("Rect")||tool.equals("Ellipse")||tool.equals("Trace");
            case "Select":return tool.equals("Select")||tool.equals("Node")||tool.equals("Sample");
            case "Nodes":return tool.equals("Node");
            case "Eraser":return tool.equals("Erase")||tool.equals("Object erase")||tool.equals("Filled erase")||tool.equals("Scissors")||tool.equals("Knife");
            case "Fill":return tool.equals("Fill")||tool.equals("Region fill");
            case "Shapes":return tool.equals("Line")||tool.equals("Rect")||tool.equals("Ellipse");
            case "Stencils":return tool.equals("Trace");
            case "Pan":return tool.equals("Pan");
            default:return false;
        }
    }
    public static String railIcon(String label){
        switch(label){case "Bézier":return "ink";case "Select":return "select";case "Nodes":return "nodes";case "Eraser":return "erase";case "Fill":return "fill";case "Shapes":case "Stencils":return "shapes";case "Pan":return "move";default:return "pen";}
    }
}
