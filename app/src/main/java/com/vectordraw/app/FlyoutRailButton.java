package com.vectordraw.app;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Left-rail tool button with a slide-to-select flyout. A quick tap runs the default action. Holding still for 220 ms pops a
 * horizontal pill of related tools beside the button; slide onto one (28 dp vertical slop) and lift to choose it. Lifting
 * without sliding leaves the pill open so a choice can be tapped; a touch elsewhere closes it. Moving before the flyout opens
 * cancels it, so the rail still scrolls. The button asks the system not to treat its area as an edge back gesture, so the
 * slide is not taken for Back when the rail is at the screen edge. Accessibility services get the same choices through the
 * long-click action, as a list.
 */
final class FlyoutRailButton extends Button {
    static final long HOLD_MS = 220;
    static final int EXCLUSION_DP = 36;

    static final class Option {
        final String label, icon;
        final Runnable onSelect;
        Option(String label, String icon, Runnable onSelect) {
            this.label = label; this.icon = icon; this.onSelect = onSelect;
        }
    }

    private final List<Option> options;
    private final String title;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final int touchSlop;
    private final Paint indicatorPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path triangle = new Path();
    private int hoveredIndex = -1;
    private float downX, downY;
    private boolean flyoutOpen;
    private PopupWindow popup;
    private LinearLayout container;
    private final Runnable openFlyout = this::showFlyout;

    FlyoutRailButton(Context context, String label, String icon, List<Option> options, Runnable defaultTapAction) {
        super(context);
        this.title = label;
        this.options = Collections.unmodifiableList(new ArrayList<>(options));
        this.touchSlop = ViewConfiguration.get(context).getScaledTouchSlop();
        setAllCaps(false);
        setText(label);
        setTextSize(10);
        setPadding(DarkChrome.dp(context, 2), DarkChrome.dp(context, 3), DarkChrome.dp(context, 2), DarkChrome.dp(context, 3));
        setMinWidth(0); setMinimumWidth(0);
        setMinHeight(DarkChrome.dp(context, 48)); setMinimumHeight(DarkChrome.dp(context, 48));
        DarkChrome.style(this, false);
        DarkChrome.icon(this, icon, false);
        setOnClickListener(v -> defaultTapAction.run());
        setOnLongClickListener(v -> { chooser(); return true; });
        indicatorPaint.setStyle(Paint.Style.FILL);
        StringBuilder names = new StringBuilder();
        for (Option o : this.options) names.append(names.length() == 0 ? "" : ", ").append(o.label);
        setContentDescription(label + ". Hold for " + names);
        setAccessibilityDelegate(new View.AccessibilityDelegate() {
            @Override public void onInitializeAccessibilityNodeInfo(View host, AccessibilityNodeInfo info) {
                super.onInitializeAccessibilityNodeInfo(host, info);
                info.removeAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_LONG_CLICK);
                info.addAction(new AccessibilityNodeInfo.AccessibilityAction(AccessibilityNodeInfo.ACTION_LONG_CLICK, "Choose " + title + " tool"));
            }
        });
    }

    List<Option> options() { return options; }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (options.size() > 1) {
            float sz = DarkChrome.dp(getContext(), 6);
            float r = getWidth() - DarkChrome.dp(getContext(), 4);
            float b = getHeight() - DarkChrome.dp(getContext(), 4);
            indicatorPaint.setColor(isSelected() ? DarkChrome.ACCENT : DarkChrome.MUTED);
            triangle.reset();
            triangle.moveTo(r, b); triangle.lineTo(r - sz, b); triangle.lineTo(r, b - sz);
            triangle.close();
            canvas.drawPath(triangle, indicatorPaint);
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (options.size() <= 1) return super.onTouchEvent(event);
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                if (popup != null) dismissFlyout();
                downX = event.getRawX(); downY = event.getRawY();
                flyoutOpen = false; hoveredIndex = -1;
                handler.removeCallbacks(openFlyout);
                handler.postDelayed(openFlyout, HOLD_MS);
                return super.onTouchEvent(event);
            case MotionEvent.ACTION_MOVE:
                if (flyoutOpen) { updateHover(event.getRawX(), event.getRawY()); return true; }
                if (Math.hypot(event.getRawX() - downX, event.getRawY() - downY) > touchSlop) handler.removeCallbacks(openFlyout);
                return super.onTouchEvent(event);
            case MotionEvent.ACTION_UP:
                handler.removeCallbacks(openFlyout);
                if (flyoutOpen) {
                    updateHover(event.getRawX(), event.getRawY());
                    int chosen = hoveredIndex;
                    if (chosen < 0) { pin(); return true; }
                    dismissFlyout();
                    if (chosen < options.size()) options.get(chosen).onSelect.run();
                    return true;
                }
                return super.onTouchEvent(event);
            case MotionEvent.ACTION_CANCEL:
                handler.removeCallbacks(openFlyout);
                if (flyoutOpen) { dismissFlyout(); return true; }
                return super.onTouchEvent(event);
            default:
                return flyoutOpen || super.onTouchEvent(event);
        }
    }

    private void showFlyout() {
        if (!isAttachedToWindow() || !isEnabled()) return;
        flyoutOpen = true;
        // Retire the native press: no click, no long click, no pressed ripple once the flyout owns the gesture.
        MotionEvent cancel = MotionEvent.obtain(0, 0, MotionEvent.ACTION_CANCEL, 0, 0, 0);
        super.onTouchEvent(cancel);
        cancel.recycle();
        cancelLongPress();
        setPressed(false);
        performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
        if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);

        Context ctx = getContext();
        container = new LinearLayout(ctx);
        container.setOrientation(LinearLayout.HORIZONTAL);
        int pad = DarkChrome.dp(ctx, 4);
        container.setPadding(pad, pad, pad, pad);
        GradientDrawable bg = DarkChrome.rounded(ctx, DarkChrome.PANEL, DarkChrome.ACCENT);
        bg.setCornerRadius(DarkChrome.dp(ctx, 14));
        container.setBackground(bg);
        for (int i = 0; i < options.size(); i++) {
            Option opt = options.get(i);
            Button item = new Button(ctx);
            item.setText(opt.label); item.setTextSize(10); item.setAllCaps(false);
            item.setMinWidth(DarkChrome.dp(ctx, 54)); item.setMinimumWidth(DarkChrome.dp(ctx, 54));
            item.setMinHeight(DarkChrome.dp(ctx, 52)); item.setMinimumHeight(DarkChrome.dp(ctx, 52));
            item.setPadding(DarkChrome.dp(ctx, 4), DarkChrome.dp(ctx, 4), DarkChrome.dp(ctx, 4), DarkChrome.dp(ctx, 4));
            item.setClickable(false); item.setFocusable(false);
            DarkChrome.style(item, false);
            DarkChrome.icon(item, opt.icon, false);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            if (i > 0) lp.leftMargin = DarkChrome.dp(ctx, 3);
            container.addView(item, lp);
        }
        popup = new PopupWindow(container, LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT, false);
        popup.setTouchable(false);
        popup.setBackgroundDrawable(new ColorDrawable(0));
        popup.setElevation(DarkChrome.dp(ctx, 8));
        container.measure(MeasureSpec.UNSPECIFIED, MeasureSpec.UNSPECIFIED);
        int w = container.getMeasuredWidth(), h = container.getMeasuredHeight(), gap = DarkChrome.dp(ctx, 6), margin = DarkChrome.dp(ctx, 4);
        int[] loc = new int[2];
        getLocationInWindow(loc);
        View root = getRootView();
        int windowW = root.getWidth(), windowH = root.getHeight();
        boolean railOnRight = loc[0] + getWidth() / 2 > windowW / 2;
        int x = railOnRight ? loc[0] - w - gap : loc[0] + getWidth() + gap;
        x = Math.max(margin, Math.min(x, windowW - w - margin));
        int y = Math.max(margin, Math.min(loc[1] + (getHeight() - h) / 2, windowH - h - margin));
        popup.showAtLocation(this, Gravity.NO_GRAVITY, x, y);
    }

    private void updateHover(float rawX, float rawY) {
        if (container == null) return;
        int[] loc = new int[2];
        container.getLocationOnScreen(loc);
        int slopY = DarkChrome.dp(getContext(), 28);
        int found = -1;
        for (int i = 0; i < container.getChildCount(); i++) {
            View child = container.getChildAt(i);
            if (rawX >= loc[0] + child.getLeft() && rawX <= loc[0] + child.getRight()
                    && rawY >= loc[1] + child.getTop() - slopY && rawY <= loc[1] + child.getBottom() + slopY) {
                found = i; break;
            }
        }
        if (found == hoveredIndex) return;
        hoveredIndex = found;
        if (hoveredIndex >= 0) performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
        for (int i = 0; i < container.getChildCount(); i++) {
            Button child = (Button) container.getChildAt(i);
            boolean active = i == hoveredIndex;
            DarkChrome.style(child, active);
            DarkChrome.icon(child, options.get(i).icon, active);
        }
    }

    /** Lifted without choosing: keep the pill open as a tappable menu until a choice or an outside touch. */
    private void pin() {
        if (popup == null || container == null) { dismissFlyout(); return; }
        flyoutOpen = false;
        if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(false);
        for (int i = 0; i < container.getChildCount(); i++) {
            Button child = (Button) container.getChildAt(i);
            Option opt = options.get(i);
            child.setClickable(true);
            child.setOnClickListener(v -> { dismissFlyout(); opt.onSelect.run(); });
        }
        PopupWindow p = popup;
        p.setOnDismissListener(() -> { if (popup == p) { popup = null; container = null; hoveredIndex = -1; } });
        p.setOutsideTouchable(true);
        p.setTouchable(true);
        p.update();
    }

    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        super.onLayout(changed, left, top, right, bottom);
        // Hold-and-slide starts at the screen edge when the rail is on the left: keep the system back gesture off this button.
        // Android honours at most 200 dp of exclusion per edge, counted from the bottom, so each button excludes only its
        // central band (36 dp): five rail flyouts fit within the limit and a touch near a button's centre is always ours.
        int h = bottom - top, band = Math.min(h, DarkChrome.dp(getContext(), EXCLUSION_DP)), y = (h - band) / 2;
        setSystemGestureExclusionRects(Collections.singletonList(new Rect(0, y, right - left, y + band)));
    }

    private void dismissFlyout() {
        if (popup != null && popup.isShowing()) popup.dismiss();
        popup = null; container = null; flyoutOpen = false; hoveredIndex = -1;
        if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(false);
    }

    /** Same choices as the flyout, for accessibility services and anyone who long-clicks without sliding. */
    private void chooser() {
        String[] labels = new String[options.size()];
        for (int i = 0; i < labels.length; i++) labels[i] = options.get(i).label;
        new AlertDialog.Builder(getContext()).setTitle(title).setItems(labels, (d, i) -> options.get(i).onSelect.run()).setNegativeButton("Cancel", null).show();
    }

    @Override
    protected void onDetachedFromWindow() {
        handler.removeCallbacks(openFlyout);
        dismissFlyout();
        super.onDetachedFromWindow();
    }
}
