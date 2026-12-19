package com.vectordraw.app;

import android.content.Context;
import com.vectordraw.core.Brush;
import com.vectordraw.core.PressPolicy;
import java.util.function.DoubleConsumer;
import java.util.function.IntConsumer;
import com.vectordraw.core.ContextTools;
import com.vectordraw.core.EditorCommands;
import com.vectordraw.core.WorkspaceLayout;
import com.vectordraw.core.EditorModes;
import java.util.EnumMap;
import java.util.Locale;
import java.util.List;
import java.util.function.Consumer;
import android.os.Build;
import android.view.*;
import android.widget.*;

/** Persistent mode strip and independent dock state. Owns view bindings, not document state. */
final class EditorChrome {
    private final Button mode, viewButton, layers, snap, undo, redo;
    private Runnable undoAction,redoAction;
    private final EnumMap<ContextTools.Command,Button> contextButtons=new EnumMap<>(ContextTools.Command.class);
    private int globalColumns;
    private Integer displayedColor;
    private double latestWidth; private int latestOpacity;
    private DoubleConsumer widthCommit; private IntConsumer opacityCommit;
    private final Context context;
    private final Runnable beforeLayoutChange;
    private final LinearLayout strip, root, contextual;
    private List<ContextTools.Action> currentActions;
    private int currentColumns;
    private Consumer<ContextTools.Command> contextAction;
    private View toolDock, layerDock;
    private boolean showTools=true, showLayers=true;
    private Runnable layerActions, viewActions, dockListener;
    EditorChrome(Context context, Runnable modes, Runnable toggleSnap, Runnable beforeLayoutChange) {
        this.context=context;this.beforeLayoutChange=beforeLayoutChange;
        root=new LinearLayout(context);root.setOrientation(LinearLayout.VERTICAL);root.setMotionEventSplittingEnabled(false);root.setBackgroundColor(DarkChrome.PANEL);
        contextual=new LinearLayout(context);contextual.setOrientation(LinearLayout.VERTICAL);contextual.setMotionEventSplittingEnabled(false);root.addView(contextual,new LinearLayout.LayoutParams(-1,-2));
        strip=new LinearLayout(context);root.addView(strip,new LinearLayout.LayoutParams(-1,-2));strip.setOrientation(LinearLayout.HORIZONTAL);strip.setMotionEventSplittingEnabled(false);strip.setGravity(Gravity.CENTER_VERTICAL);strip.setBackgroundColor(DarkChrome.PANEL);
        mode=button("Options", modes);
        viewButton=button("View",()->{if(viewActions!=null)viewActions.run();});
        layers=button("Layers",()->{if(layerActions!=null)layerActions.run();});
        snap=button("Snap",toggleSnap);
        undo=button("Undo",()->{if(undoAction!=null)undoAction.run();});
        redo=button("Redo",()->{if(redoAction!=null)redoAction.run();});
        layoutGlobal();
        showLayers=true;
    }
    View view(){return root;}
    void onContextAction(Consumer<ContextTools.Command> action){contextAction=action;}
    Button undoButton(Runnable action){undoAction=action;return undo;}
    Button redoButton(Runnable action){redoAction=action;return redo;}
    void snapSettings(Runnable action){ControlPress.hold(snap,"Open snap settings",action);}
    void onScrubCommit(DoubleConsumer width,IntConsumer opacity){widthCommit=width;opacityCommit=opacity;}
    private void layoutGlobal(){
        int columns=WorkspaceLayout.globalColumns(context.getResources().getConfiguration().screenWidthDp,context.getResources().getConfiguration().fontScale);
        if(columns==globalColumns)return;globalColumns=columns;
        Button[] buttons={undo,redo,mode,layers,snap,viewButton};
        for(Button b:buttons)if(b.getParent() instanceof android.view.ViewGroup)((android.view.ViewGroup)b.getParent()).removeView(b);
        strip.removeAllViews();strip.setOrientation(LinearLayout.VERTICAL);
        for(int i=0;i<buttons.length;i+=columns){LinearLayout row=new LinearLayout(context);row.setMotionEventSplittingEnabled(false);strip.addView(row,new LinearLayout.LayoutParams(-1,-2));for(int j=i;j<Math.min(i+columns,buttons.length);j++)row.addView(buttons[j],new LinearLayout.LayoutParams(0,-2,1));}
    }
    void updateContext(List<ContextTools.Action> actions,int color,double widthMm,double eraserMm){
        latestWidth=widthMm;latestOpacity=color>>>24;
        int columns=WorkspaceLayout.contextColumns(context.getResources().getConfiguration().screenWidthDp,context.getResources().getConfiguration().fontScale,actions.size());
        if(!EditorCommands.sameSlots(actions,currentActions)||columns!=currentColumns){
            currentActions=actions;currentColumns=columns;contextual.removeAllViews();contextButtons.clear();displayedColor=null;
            for(int i=0;i<actions.size();i+=columns){
                LinearLayout row=new LinearLayout(context);row.setMotionEventSplittingEnabled(false);row.setOrientation(LinearLayout.HORIZONTAL);contextual.addView(row,new LinearLayout.LayoutParams(-1,-2));
                for(int j=i;j<Math.min(i+columns,actions.size());j++){
                    ContextTools.Action a=actions.get(j);Button b=button(a.command.label,()->{if(contextAction!=null)contextAction.accept(a.command);});
                    b.setEnabled(a.enabled);b.setContentDescription(a.command.label);row.addView(b,new LinearLayout.LayoutParams(0,-2,1));contextButtons.put(a.command,b);
                    if(a.command==ContextTools.Command.COLOR)ControlPress.hold(b,"Sample color with eyedropper",()->{if(contextAction!=null)contextAction.accept(ContextTools.Command.SAMPLE);});
                    if(a.command==ContextTools.Command.BRUSH||a.command==ContextTools.Command.OPACITY)bindScrub(b,a.command);
                }
            }
        }
        currentActions=actions;
        for(ContextTools.Action a:actions){Button b=contextButtons.get(a.command);if(b!=null&&b.isEnabled()!=a.enabled)b.setEnabled(a.enabled);}
        Button paint=contextButtons.get(ContextTools.Command.COLOR);
        if(paint!=null&&(displayedColor==null||displayedColor!=(color|0xff000000))){int rgb=color|0xff000000;displayedColor=rgb;android.graphics.drawable.GradientDrawable chip=DarkChrome.rounded(context,rgb,DarkChrome.MUTED);chip.setBounds(0,0,dp(15),dp(15));paint.setCompoundDrawables(chip,null,null,null);paint.setCompoundDrawablePadding(dp(4));paint.setContentDescription(String.format(Locale.ROOT,"Color #%06X",rgb&0xffffff));}
        value(ContextTools.Command.BRUSH,String.format(Locale.US,"Width %.3f mm",widthMm));
        value(ContextTools.Command.OPACITY,String.format(Locale.US,"Opacity %d%%",Math.round((color>>>24)*100f/255)));
        value(ContextTools.Command.ERASER,String.format(Locale.US,"Eraser · %.3f mm",eraserMm));
    }
    private void bindScrub(Button button,ContextTools.Command command){
        ControlPress.scrub(button,new ControlPress.Scrub(){
            double width; int opacity; double nextWidth; int nextOpacity;
            public void start(){width=nextWidth=latestWidth;opacity=nextOpacity=latestOpacity;}
            public void preview(double upDp){if(command==ContextTools.Command.BRUSH){nextWidth=PressPolicy.width(width,upDp);value(command,String.format(Locale.US,"Width %.3f mm",nextWidth));}else{nextOpacity=PressPolicy.opacity(opacity,upDp);value(command,String.format(Locale.US,"Opacity %d%%",Math.round(nextOpacity*100f/255)));}}
            public void finish(boolean commit){if(command==ContextTools.Command.BRUSH){if(commit&&widthCommit!=null)widthCommit.accept(nextWidth);else value(command,String.format(Locale.US,"Width %.3f mm",latestWidth));}else{if(commit&&opacityCommit!=null)opacityCommit.accept(nextOpacity);else value(command,String.format(Locale.US,"Opacity %d%%",Math.round(latestOpacity*100f/255)));}}
        });
    }
    private void value(ContextTools.Command command,String label){Button b=contextButtons.get(command);if(b!=null&&!label.contentEquals(b.getText())){b.setText(label);b.setContentDescription(command.label+": "+label);}}
    void shortcuts(Runnable layerActions,Runnable viewActions){this.layerActions=layerActions;this.viewActions=viewActions;}
    void toggleTools(){beforeLayoutChange.run();showTools=!showTools;apply();}
    void toggleLayers(){beforeLayoutChange.run();showLayers=!showLayers;apply();}
    void onDockChange(Runnable listener){dockListener=listener;}
    /** Restores remembered dock visibility without treating it as a user layout change. */
    void restore(boolean tools,boolean layers){showTools=tools;showLayers=layers;apply();}
    void bind(View toolDock, View layerDock){this.toolDock=toolDock;this.layerDock=layerDock;apply();}
    boolean toolsVisible(){return showTools;}
    boolean layersVisible(){return showLayers;}
    boolean anyHidden(){return !showTools||!showLayers;}
    void toggleBoth(){beforeLayoutChange.run();boolean show=anyHidden();showTools=showLayers=show;apply();}
    void showBoth(){beforeLayoutChange.run();showTools=showLayers=true;apply();}
    void adapt(int screenWidthDp){layoutGlobal();apply();}
    void showLayerDock(){if(!showLayers){beforeLayoutChange.run();showLayers=true;apply();}}
    private void apply(){if(toolDock!=null)toolDock.setVisibility(showTools?View.VISIBLE:View.GONE);if(layerDock!=null)layerDock.setVisibility(showLayers?View.VISIBLE:View.GONE);state(layers,showLayers,"Layer dock");layers.setContentDescription(showLayers?"Layers, hide layer dock":"Layers, show layer dock");viewButton.setContentDescription("View and workspace settings");if(dockListener!=null)dockListener.run();}
    void update(String label,boolean snapping){mode.setContentDescription("Options for active tool: "+label);state(snap,snapping,"Snapping");}
    private void state(Button b,boolean selected,String description){if(b.getBackground()==null||b.isSelected()!=selected)DarkChrome.style(b,selected);b.setContentDescription(description+(selected?" on":" off"));}
    private Button button(String name,Runnable action){Button b=new Button(context);b.setText(name);b.setAllCaps(false);b.setTextSize(11);b.setMinHeight(dp(48));b.setMinimumHeight(dp(48));b.setMinWidth(0);b.setMinimumWidth(0);b.setPadding(dp(3),dp(3),dp(3),dp(3));DarkChrome.style(b,false);b.setOnClickListener(v->action.run());return b;}
    private int dp(float n){return Math.round(n*context.getResources().getDisplayMetrics().density);}
    static void updateToolRail(LinearLayout tools,String tool,Brush.Tip tip){
        for(int i=0;i<tools.getChildCount();i++){
            View child=tools.getChildAt(i);
            // The rail also holds non-button controls (039 size and opacity scrubbers): refresh them, never cast them.
            if(!(child instanceof Button)){if(child instanceof RailScrubPill)((RailScrubPill)child).sync();else child.invalidate();continue;}
            Button b=(Button)child;String text=b.getText().toString();
            if("finger-toggle".equals(b.getTag()))continue;if("brush-group".equals(b.getTag())){
                boolean active="Pencil".equals(tool);String name=tip==Brush.Tip.TECHNICAL?"Tech pen":EditorModes.label("Pencil",tip).replace(" brush", "");
                String suffix=b instanceof FlyoutRailButton?"":" ▾",label=active?name+suffix:"Brushes"+suffix;
                if(!label.contentEquals(b.getText())||b.isSelected()!=active){b.setText(label);DarkChrome.style(b,active);DarkChrome.icon(b,new String[]{"pen","round","ink","chisel","taper"}[tip.ordinal()],active);}
                b.setContentDescription("Brushes, current "+name+". Tap for the brush list; hold and slide to choose a nib or Settings");continue;
            }
            boolean active=WorkspaceLayout.activeRail(tool,text);
            if(b.isSelected()!=active){DarkChrome.style(b,active);String icon=WorkspaceLayout.railIcon(text);DarkChrome.icon(b,icon,active);}
        }
    }
    static void installInsets(Window window,View root){
        window.getDecorView().setSystemUiVisibility(window.getDecorView().getSystemUiVisibility() & ~(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR));
        if(Build.VERSION.SDK_INT>=30)window.setDecorFitsSystemWindows(false);
        root.setOnApplyWindowInsetsListener((v,in)->{
            if(Build.VERSION.SDK_INT>=30){android.graphics.Insets safe=in.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());v.setPadding(safe.left,safe.top,safe.right,safe.bottom);return WindowInsets.CONSUMED;}
            android.graphics.Insets safe=in.getSystemWindowInsets();android.view.DisplayCutout cut=in.getDisplayCutout();
            v.setPadding(Math.max(safe.left,cut==null?0:cut.getSafeInsetLeft()),Math.max(safe.top,cut==null?0:cut.getSafeInsetTop()),Math.max(safe.right,cut==null?0:cut.getSafeInsetRight()),Math.max(safe.bottom,cut==null?0:cut.getSafeInsetBottom()));return in.consumeSystemWindowInsets();
        });
        root.requestApplyInsets();
    }
}
