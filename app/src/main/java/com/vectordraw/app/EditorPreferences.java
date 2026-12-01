package com.vectordraw.app;

import android.content.SharedPreferences;
import com.vectordraw.core.ToolSettings;
import com.vectordraw.core.Brush;
import com.vectordraw.core.BrushPreset;
import java.util.EnumMap;

/** Persist independent editor defaults without touching a project's undo history. */
final class EditorPreferences {
    private final SharedPreferences prefs; private ToolSettings last; private final EnumMap<Brush.Tip,BrushPreset> presets=new EnumMap<>(Brush.Tip.class);
    EditorPreferences(SharedPreferences prefs){this.prefs=prefs;}
    ToolSettings read(){return new ToolSettings(ToolSettings.tip(prefs.getString("lastTip","TECHNICAL")),prefs.getInt("lastColor",0xff202020),prefs.getInt("lastFill",0),
        Double.longBitsToDouble(prefs.getLong("lastWidth",Double.doubleToLongBits(.65))),Double.longBitsToDouble(prefs.getLong("lastGrid",Double.doubleToLongBits(5))),Double.longBitsToDouble(prefs.getLong("lastEraser",Double.doubleToLongBits(3))),prefs.getBoolean("lastSnap",false),prefs.getBoolean("lastShowGrid",false),prefs.getBoolean("lastIntersectionSnap",false));}
    void write(ToolSettings s){if(last!=null&&last.tip==s.tip&&last.color==s.color&&last.fill==s.fill&&last.width==s.width&&last.grid==s.grid&&last.eraser==s.eraser&&last.snap==s.snap&&last.showGrid==s.showGrid&&last.intersections==s.intersections)return;last=s;prefs.edit().putString("lastTip",s.tip.name()).putInt("lastColor",s.color).putInt("lastFill",s.fill).putLong("lastWidth",Double.doubleToLongBits(s.width)).putLong("lastGrid",Double.doubleToLongBits(s.grid)).putLong("lastEraser",Double.doubleToLongBits(s.eraser)).putBoolean("lastSnap",s.snap).putBoolean("lastShowGrid",s.showGrid).putBoolean("lastIntersectionSnap",s.intersections).apply();}
    /** Seed every nib from the last global settings once when upgrading. */
    void initBrushes(BrushPreset legacy){
        for(Brush.Tip tip:Brush.Tip.values()){
            String key="brush.v1."+tip.name()+"."; BrushPreset value=legacy;
            try{if(prefs.contains(key+"width")) value=new BrushPreset(readDouble(key+"width",legacy.width),readDouble(key+"pressure",legacy.dynamics.pressure),readDouble(key+"tilt",legacy.dynamics.tilt),readDouble(key+"smooth",legacy.dynamics.smoothingMm));}catch(IllegalArgumentException|ClassCastException bad){value=legacy;}
            presets.put(tip,value); persistBrush(tip,value);
        }
    }
    BrushPreset brush(Brush.Tip tip){BrushPreset p=presets.get(tip);return p==null?BrushPreset.defaults():p;}
    void writeBrush(Brush.Tip tip,BrushPreset value){if(value.same(presets.get(tip)))return;presets.put(tip,value);persistBrush(tip,value);}
    private double readDouble(String key,double fallback){return Double.longBitsToDouble(prefs.getLong(key,Double.doubleToLongBits(fallback)));}
    private void persistBrush(Brush.Tip tip,BrushPreset p){String key="brush.v1."+tip.name()+".";prefs.edit().putLong(key+"width",Double.doubleToLongBits(p.width)).putLong(key+"pressure",Double.doubleToLongBits(p.dynamics.pressure)).putLong(key+"tilt",Double.doubleToLongBits(p.dynamics.tilt)).putLong(key+"smooth",Double.doubleToLongBits(p.dynamics.smoothingMm)).apply();}
    String hint(String tool){String text;
        switch(tool){case "Node":text="Tap an outline, then drag its exposed nodes. Exact coordinates are in the mode menu.";break;case "Pen":text="Tap for anchors, drag for handles. Finish or close the path from the Draw drawer.";break;case "Region fill":text="Tap an enclosed region on the active layer. Original outlines stay intact.";break;case "Scissors":text="Tap an unfilled contour to cut it. Undo restores the original.";break;case "Trace":text="Drag along the stencil boundary. Move the guide using its handle.";break;case "Move layer":text="Drag to move, pinch to scale or rotate. Lift to commit one undo step.";break;default:return null;}
        String key="hint.v1."+tool;if(prefs.getBoolean(key,false))return null;prefs.edit().putBoolean(key,true).apply();return text;
    }
}
