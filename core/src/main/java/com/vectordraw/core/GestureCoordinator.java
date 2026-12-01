package com.vectordraw.core;
/** Screen-space drag hysteresis and pointer arbitration; Android owns event delivery. */
public final class GestureCoordinator {
    private boolean moved; private double x,y;
    public void begin(double x,double y){this.x=x;this.y=y;moved=false;}
    public boolean update(double x,double y,double threshold){if(!Double.isFinite(threshold)||threshold<0)throw new IllegalArgumentException("Invalid drag threshold");moved|=Math.hypot(x-this.x,y-this.y)>=threshold;return moved;}
    public static boolean retainPen(boolean drawing,boolean activePen){return drawing&&activePen;}
    public static boolean takeOver(boolean arrivingPen,boolean pan){return arrivingPen&&!pan;}
}
