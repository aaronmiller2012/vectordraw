package com.vectordraw.app;

import android.content.Context;
import android.view.View;
import android.widget.*;
import com.vectordraw.core.SliderRange;
import java.util.Locale;

/** Slider-only numeric field. Retains exact initial value until deliberately changed. */
final class NumericSlider extends LinearLayout {
    private final SliderRange full; private SliderRange range;
    private final String title; private final TextView label; private final SeekBar bar; private final Button mode,reset,minus,plus;
    private double value; private Runnable changed=()->{};
    NumericSlider(Context c,String title,double initial,SliderRange full){
        super(c);this.title=title;this.full=full;range=full;value=full.clamp(initial);setOrientation(VERTICAL);
        label=new TextView(c);label.setTextColor(DarkChrome.TEXT);addView(label);
        LinearLayout row=new LinearLayout(c);row.setOrientation(HORIZONTAL);row.setGravity(android.view.Gravity.CENTER_VERTICAL);addView(row,new LayoutParams(-1,-2));
        minus=button(c,"−","Decrease "+title);row.addView(minus,new LayoutParams(DarkChrome.dp(c,48),-2));
        bar=new SeekBar(c);bar.setId(View.generateViewId());bar.setMinimumHeight(DarkChrome.dp(c,48));bar.setContentDescription(title);label.setLabelFor(bar.getId());row.addView(bar,new LayoutParams(0,-2,1));
        plus=button(c,"+","Increase "+title);row.addView(plus,new LayoutParams(DarkChrome.dp(c,48),-2));
        LinearLayout precision=new LinearLayout(c);addView(precision,new LayoutParams(-1,-2));mode=button(c,"Finer range","Narrow slider range for "+title);reset=button(c,"Full range","Restore full range for "+title);precision.addView(mode,new LayoutParams(0,-2,1));precision.addView(reset,new LayoutParams(0,-2,1));precision.setVisibility(full.ticks()<=200?GONE:VISIBLE);
        sync();bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar s,int p,boolean user){if(user){value=range.value(p);readout();changed.run();}}public void onStartTrackingTouch(SeekBar s){}public void onStopTrackingTouch(SeekBar s){}});
        minus.setOnClickListener(v->nudge(-1));plus.setOnClickListener(v->nudge(1));mode.setOnClickListener(v->{range=range.fine(value);sync();});reset.setOnClickListener(v->{range=full;sync();});
    }
    private Button button(Context c,String text,String desc){Button b=new Button(c);b.setText(text);b.setTextSize(12);b.setContentDescription(desc);b.setMinWidth(0);b.setMinimumWidth(0);b.setMinHeight(DarkChrome.dp(c,48));b.setMinimumHeight(DarkChrome.dp(c,48));b.setPadding(0,0,0,0);DarkChrome.style(b,false);return b;}
    private void readout(){String s=String.format(Locale.US,"%.6f",value).replaceAll("0+$","").replaceAll("\\.$","");label.setText(title+" · "+s);bar.setContentDescription(title+", "+s);}
    private void sync(){bar.setMax(range.ticks());bar.setProgress(range.progress(value));readout();reset.setEnabled(isEnabled()&&range!=full);}
    private void nudge(int d){value=full.nudge(value,d);if(value<range.min||value>range.max)range=full.fine(value);sync();changed.run();}
    double value(){return value;}
    void setValue(double v){value=full.clamp(v);if(value<range.min||value>range.max)range=full;sync();changed.run();}
    void onChange(Runnable listener){changed=listener;}
    @Override public void setEnabled(boolean enabled){super.setEnabled(enabled);if(bar!=null){bar.setEnabled(enabled);mode.setEnabled(enabled);reset.setEnabled(enabled&&range!=full);minus.setEnabled(enabled);plus.setEnabled(enabled);label.setAlpha(enabled?1f:.5f);}}
}
