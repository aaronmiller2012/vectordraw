package com.vectordraw.core;

/** Per-nib editor settings; intentionally outside the document codec and undo history. */
public final class BrushPreset {
    public final double width;
    public final StrokeDynamics.Settings dynamics;
    public BrushPreset(double width, double pressure, double tilt, double smoothing) {
        if (!Double.isFinite(width) || width < .001 || width > 100) throw new IllegalArgumentException("Width must be 0.001–100 mm");
        this.width=width;
        this.dynamics=new StrokeDynamics.Settings(pressure,tilt,smoothing);
    }
    public static BrushPreset defaults(){return new BrushPreset(.65,1,0,.02);}
    public boolean same(BrushPreset other){return other!=null&&width==other.width&&dynamics.pressure==other.dynamics.pressure&&dynamics.tilt==other.dynamics.tilt&&dynamics.smoothingMm==other.dynamics.smoothingMm;}
    /** Logarithmic width control; exact numeric entry remains available. */
    public static double widthAt(int progress){int p=Math.max(0,Math.min(1000,progress));return Math.pow(10,-3+5*p/1000.0);}
    public static int progressAt(double width){if(!Double.isFinite(width)||width<=0)throw new IllegalArgumentException("Invalid width");return (int)Math.round(Math.max(0,Math.min(1000,(Math.log10(width)+3)*200)));}
}
