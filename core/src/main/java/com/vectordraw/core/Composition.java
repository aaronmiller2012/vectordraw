package com.vectordraw.core;

/** Stable on-disk identifiers; no Android dependencies. SVG CSS names follow CSS Compositing. */
public enum Composition {
    NORMAL(0,"Normal","normal"), MULTIPLY(1,"Multiply","multiply"), SCREEN(2,"Screen","screen"),
    OVERLAY(3,"Overlay","overlay"), DARKEN(4,"Darken","darken"), LIGHTEN(5,"Lighten","lighten"),
    COLOR_DODGE(6,"Color dodge","color-dodge"), COLOR_BURN(7,"Color burn","color-burn"),
    HARD_LIGHT(8,"Hard light","hard-light"), SOFT_LIGHT(9,"Soft light","soft-light"),
    DIFFERENCE(10,"Difference","difference"), EXCLUSION(11,"Exclusion","exclusion"),
    HUE(12,"Hue","hue"), SATURATION(13,"Saturation","saturation"), COLOR(14,"Color","color"),
    LUMINOSITY(15,"Luminosity","luminosity");
    public final int id; public final String label,css;
    Composition(int id,String label,String css){this.id=id;this.label=label;this.css=css;}
    public static Composition fromId(int id){for(Composition m:values())if(m.id==id)return m;throw new IllegalArgumentException("Unknown layer blend mode");}
}
