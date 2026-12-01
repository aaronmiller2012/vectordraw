package com.vectordraw.app;

import android.app.AlertDialog;
import android.content.Context;
import android.view.*;
import android.widget.*;
import com.vectordraw.core.WorkspaceLayout;

/** Compact bottom-docked, icon-labelled action sheets. Each sheet has a bounded number of tiles. */
final class ToolDrawer {
    static final class Item { final String label,icon; final Runnable action,longAction; final String unavailable; Item(String label,String icon,Runnable action){this(label,icon,action,null);} Item(String label,String icon,Runnable action,Runnable longAction){this(label,icon,action,longAction,null);} Item(String label,String icon,Runnable action,Runnable longAction,String unavailable){this.label=label;this.icon=icon;this.action=action;this.longAction=longAction;this.unavailable=unavailable;} }
    static Item item(String label,String icon,Runnable action){return new Item(label,icon,action);}
    static void show(Context context,String title,String hint,Item... items){
        LinearLayout content=new LinearLayout(context);content.setOrientation(LinearLayout.VERTICAL);content.setMotionEventSplittingEnabled(false);content.setPadding(dp(context,12),dp(context,4),dp(context,12),dp(context,12));
        if(hint!=null&&!hint.isEmpty()){TextView note=new TextView(context);note.setText(hint);note.setTextColor(DarkChrome.MUTED);note.setTextSize(13);note.setPadding(dp(context,4),0,dp(context,4),dp(context,10));content.addView(note);}
        ScrollView sc=new ScrollView(context);sc.addView(content);sc.setFillViewport(false);
        AlertDialog dialog=new AlertDialog.Builder(context).setTitle(title).setView(sc).setNegativeButton("Close",null).create();
        int columns=WorkspaceLayout.drawerColumns(context.getResources().getConfiguration().screenWidthDp,context.getResources().getConfiguration().fontScale);
        for(int i=0;i<items.length;i+=columns){LinearLayout row=new LinearLayout(context);row.setGravity(Gravity.CENTER);row.setMotionEventSplittingEnabled(false);content.addView(row,new LinearLayout.LayoutParams(-1,-2));for(int j=i;j<i+columns;j++){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMargins(dp(context,3),dp(context,3),dp(context,3),dp(context,3));if(j>=items.length){View spacer=new View(context);row.addView(spacer,lp);continue;}Item it=items[j];Button b=new Button(context);b.setText(it.unavailable==null?it.label:it.label+"\n"+it.unavailable);b.setContentDescription(it.label+(it.unavailable==null?"":". Unavailable: "+it.unavailable)+(it.longAction==null?"":". Hold for settings"));b.setTextSize(12);b.setGravity(Gravity.CENTER);b.setMinHeight(dp(context,64));b.setMinimumHeight(dp(context,64));b.setMinimumWidth(0);b.setMinWidth(0);b.setPadding(dp(context,5),dp(context,5),dp(context,5),dp(context,5));DarkChrome.style(b,false);DarkChrome.icon(b,it.icon,false);b.setOnClickListener(v->{dialog.dismiss();it.action.run();});b.setEnabled(it.unavailable==null);if(it.longAction!=null&&it.unavailable==null)ControlPress.hold(b,"Open "+it.label+" settings",()->{dialog.dismiss();it.longAction.run();});row.addView(b,lp);}}
        dialog.show();Window w=dialog.getWindow();if(w!=null){w.setGravity(Gravity.BOTTOM);w.setLayout(-1,-2);}
    }
    static void indexed(Context c,String title,String[] labels,String[] icons,java.util.function.IntConsumer action){if(labels.length!=icons.length)throw new IllegalArgumentException("Drawer inventory mismatch");Item[] items=new Item[labels.length];for(int i=0;i<items.length;i++){final int k=i;items[i]=item(labels[i],icons[i],()->action.accept(k));}show(c,title,null,items);}
    static void subset(Context c,String title,String[] labels,String[] icons,int[] indices,java.util.function.IntConsumer action){Item[] items=new Item[indices.length];for(int i=0;i<items.length;i++){final int k=indices[i];items[i]=item(labels[k],icons[k],()->action.accept(k));}show(c,title,null,items);}
    private static int dp(Context c,float n){return DarkChrome.dp(c,n);}
}
