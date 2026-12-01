package com.vectordraw.core;

/** Validated editor preferences. Session policy is deliberately not document geometry. */
public final class ToolSettings {
    public final Brush.Tip tip;
    public final int color, fill;
    public final double width, grid, eraser;
    public final boolean snap, showGrid, intersections;
    public ToolSettings(Brush.Tip tip,int color,int fill,double width,double grid,double eraser,boolean snap,boolean showGrid,boolean intersections){
        this.tip=java.util.Objects.requireNonNull(tip);this.color=color;this.fill=fill;
        this.width=range(width,.001,100,.65);this.grid=range(grid,.001,1000,5);this.eraser=range(eraser,.001,100,3);
        this.snap=snap;this.showGrid=showGrid;this.intersections=intersections;
    }
    private static double range(double n,double min,double max,double fallback){return Double.isFinite(n)&&n>=min&&n<=max?n:fallback;}
    public static Brush.Tip tip(String value){try{return Brush.Tip.valueOf(value);}catch(IllegalArgumentException|NullPointerException e){return Brush.Tip.TECHNICAL;}}
    public static String blocked(Document.Layer l,boolean unclipped){
        if(!l.visible)return "Hidden layer: "+l.name;
        if(l.locked)return "Locked layer: "+l.name;
        if(l.opacity==0)return "Transparent layer: "+l.name;
        if(unclipped&&l.clip!=null)return "Release clipping mask on "+l.name+" first";
        return null;
    }
}
