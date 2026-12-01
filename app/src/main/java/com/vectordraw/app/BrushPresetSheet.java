package com.vectordraw.app;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import com.vectordraw.core.SliderRange;
import android.view.*;
import android.widget.*;
import com.vectordraw.core.Brush;
import com.vectordraw.core.BrushPreset;
import com.vectordraw.core.Document;
import com.vectordraw.core.Geometry.V;
import java.util.ArrayList;
import java.util.Locale;
import java.util.function.Consumer;

/** Transactional per-tip settings. Preview only; Apply is the only preference mutation. */
final class BrushPresetSheet {
    private final Context context; private final Brush.Tip tip; private final Consumer<BrushPreset> apply;
    private final BrushPreset initial; private NumericSlider width,smoothing,pressure,tilt;  private Preview preview;
    BrushPresetSheet(Context context,Brush.Tip tip,BrushPreset initial,Consumer<BrushPreset> apply){this.context=context;this.tip=tip;this.initial=initial;this.apply=apply;}
    private int dp(float n){return DarkChrome.dp(context,n);}
    private TextView label(LinearLayout parent,String value){TextView t=new TextView(context);t.setText(value);t.setTextColor(DarkChrome.TEXT);t.setPadding(0,dp(8),0,0);parent.addView(t);return t;}
    private NumericSlider slider(LinearLayout l,String title,double value,double min,double max,double step,SliderRange.Mapping m){NumericSlider s=new NumericSlider(context,title,value,new SliderRange(min,max,step,m));l.addView(s);return s;}
    private BrushPreset values(){return new BrushPreset(width.value(),pressure.value()/100,tilt.value()/100,smoothing.value());}
    private void update(){try{preview.update(values());}catch(IllegalArgumentException ex){preview.update(null);}}
    void show(){LinearLayout l=new LinearLayout(context);l.setOrientation(LinearLayout.VERTICAL);l.setPadding(dp(20),0,dp(20),dp(12));TextView help=label(l,tip==Brush.Tip.TECHNICAL?"Technical pen keeps a constant width.":"Pressure and tilt control the nib response. Settings apply to this brush only.");help.setTextColor(DarkChrome.MUTED);preview=new Preview();l.addView(preview,new LinearLayout.LayoutParams(-1,dp(96)));width=slider(l,"Stroke size (mm)",initial.width,.001,100,.001,SliderRange.Mapping.LOG);pressure=slider(l,"Pressure influence (%)",initial.dynamics.pressure*100,0,100,1,SliderRange.Mapping.LINEAR);tilt=slider(l,"Tilt influence (%)",initial.dynamics.tilt*100,0,100,1,SliderRange.Mapping.LINEAR);smoothing=slider(l,"Smoothing limit (mm)",initial.dynamics.smoothingMm,0,5,.001,SliderRange.Mapping.LINEAR);pressure.setEnabled(tip!=Brush.Tip.TECHNICAL);tilt.setEnabled(tip!=Brush.Tip.TECHNICAL);for(NumericSlider s:new NumericSlider[]{width,pressure,tilt,smoothing})s.onChange(this::update);
        ScrollView sc=new ScrollView(context);sc.addView(l);AlertDialog dialog=new AlertDialog.Builder(context).setTitle(tip.name().substring(0,1)+tip.name().substring(1).toLowerCase(Locale.ROOT)+" brush settings").setView(sc).setPositiveButton("Apply",null).setNeutralButton("Reset",null).setNegativeButton("Cancel",null).create();dialog.setOnShowListener(d->{dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{try{apply.accept(values());dialog.dismiss();}catch(IllegalArgumentException ex){Toast.makeText(context,ex.getMessage(),Toast.LENGTH_LONG).show();}});dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v->{BrushPreset p=BrushPreset.defaults();width.setValue(p.width);smoothing.setValue(p.dynamics.smoothingMm);pressure.setValue(p.dynamics.pressure*100);tilt.setValue(p.dynamics.tilt*100);});});update();dialog.show();Window w=dialog.getWindow();if(w!=null){w.setGravity(Gravity.BOTTOM);w.setLayout(-1,-2);}}
    private final class Preview extends View{private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);private Document.Shape shape;Preview(){super(context);setBackground(DarkChrome.rounded(context,DarkChrome.BG,DarkChrome.LINE));setContentDescription("Brush sample from light to heavy stylus pressure");}void update(BrushPreset p){shape=null;if(p!=null){try{ArrayList<Brush.Sample> pts=new ArrayList<>();double unit=2;for(int i=0;i<=32;i++){double t=i/32.0;pts.add(new Brush.Sample(new V(unit*(1+12*t),unit*(1.7+.3*Math.sin(t*Math.PI*2))),.1+.9*t,.45,.3,i*8));}shape=Brush.stroke(tip,pts,p.width,DarkChrome.ACCENT,.001,p.dynamics);}catch(RuntimeException ignored){}}invalidate();}@Override protected void onDraw(Canvas c){super.onDraw(c);if(shape==null)return;com.vectordraw.core.Geometry.Bounds b=shape.bounds();double w=Math.max(.001,b.maxX-b.minX+shape.width),h=Math.max(.001,b.maxY-b.minY+shape.width);double z=Math.min((getWidth()-dp(24))/w,(getHeight()-dp(18))/h);if(z<=0)return;VectorRenderer.shape(c,shape,new V(0,0),getWidth()/2.0-(b.minX+b.maxX)*z/2,getHeight()/2.0-(b.minY+b.maxY)*z/2,z,paint);}}
}
