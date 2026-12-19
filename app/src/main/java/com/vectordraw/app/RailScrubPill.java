package com.vectordraw.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;
import com.vectordraw.core.PressPolicy;
import java.util.Locale;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

/**
 * Vertical rail scrubber for size (mm, log scale) or opacity (%). Drag up or down to change the value live (PressPolicy:
 * 120 dp doubles size, 240 dp spans opacity); lift to commit. A tap opens the exact slider. While size is scrubbed the
 * canvas shows a preview ring through the callback; -1 clears it.
 */
final class RailScrubPill extends View {
    interface ScrubPreviewCallback { void onSizePreview(double mmOrNegative); }

    private final boolean isWidth;
    private final DoubleSupplier widthSupplier;
    private final DoubleConsumer widthCommit;
    private final IntSupplier alphaSupplier;
    private final IntConsumer alphaCommit;
    private final ScrubPreviewCallback previewCallback;
    private final Supplier<String> title;

    private boolean scrubbing;
    private double previewWidth;
    private int previewAlpha;
    private String described;

    private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint subPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final Path clipPath = new Path();

    static RailScrubPill forWidth(Context c, Supplier<String> title, DoubleSupplier get, DoubleConsumer commit, Runnable onTap, ScrubPreviewCallback previewCb) {
        return new RailScrubPill(c, true, title, get, commit, null, null, onTap, previewCb);
    }

    static RailScrubPill forOpacity(Context c, IntSupplier get, IntConsumer commit, Runnable onTap) {
        return new RailScrubPill(c, false, () -> "ALPHA", null, null, get, commit, onTap, null);
    }

    private RailScrubPill(Context context, boolean isWidth, Supplier<String> title,
                          DoubleSupplier widthSupplier, DoubleConsumer widthCommit,
                          IntSupplier alphaSupplier, IntConsumer alphaCommit,
                          Runnable onTap, ScrubPreviewCallback previewCallback) {
        super(context);
        this.isWidth = isWidth;
        this.title = title;
        this.widthSupplier = widthSupplier;
        this.widthCommit = widthCommit;
        this.alphaSupplier = alphaSupplier;
        this.alphaCommit = alphaCommit;
        this.previewCallback = previewCallback;

        setFocusable(true);
        setClickable(true);
        setOnClickListener(v -> onTap.run());

        bgPaint.setColor(DarkChrome.TILE);
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(DarkChrome.dp(context, 1));
        fillPaint.setColor(DarkChrome.SELECTED);
        textPaint.setColor(DarkChrome.TEXT);
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTextSize(DarkChrome.dp(context, 10));
        textPaint.setFakeBoldText(true);
        subPaint.setColor(DarkChrome.MUTED);
        subPaint.setTextAlign(Paint.Align.CENTER);
        subPaint.setTextSize(DarkChrome.dp(context, 8.5f));

        ControlPress.scrub(this, new ControlPress.Scrub() {
            double startW; int startA;
            @Override public void start() {
                scrubbing = true;
                if (isWidth) {
                    startW = previewWidth = widthSupplier.getAsDouble();
                    if (previewCallback != null) previewCallback.onSizePreview(previewWidth);
                } else {
                    startA = previewAlpha = alphaSupplier.getAsInt();
                }
                sync();
            }
            @Override public void preview(double upDp) {
                if (isWidth) {
                    previewWidth = PressPolicy.width(startW, upDp);
                    if (previewCallback != null) previewCallback.onSizePreview(previewWidth);
                } else {
                    previewAlpha = PressPolicy.opacity(startA, upDp);
                }
                sync();
            }
            @Override public void finish(boolean commit) {
                scrubbing = false;
                if (previewCallback != null) previewCallback.onSizePreview(-1);
                if (commit) {
                    if (isWidth && widthCommit != null) widthCommit.accept(previewWidth);
                    if (!isWidth && alphaCommit != null) alphaCommit.accept(previewAlpha);
                }
                sync();
            }
        });
    }

    static String widthText(double mm) {
        return mm < 10.0 ? String.format(Locale.US, "%.2f", mm) : String.format(Locale.US, "%.1f", mm);
    }

    /** Recompute the shown value and its spoken description; call after the bound value changes. Cheap when unchanged. */
    void sync() {
        String titleText = title.get(), valueText, description;
        float fraction;
        if (isWidth) {
            double val = scrubbing ? previewWidth : widthSupplier.getAsDouble();
            fraction = (float) Math.max(0.0, Math.min(1.0, (Math.log10(val) + 3.0) / 5.0));
            valueText = widthText(val);
            description = titleText.charAt(0) + titleText.substring(1).toLowerCase(Locale.ROOT) + " " + String.format(Locale.US, "%.3f", val) + " mm. Drag up or down to change; tap for exact size";
        } else {
            int alpha = scrubbing ? previewAlpha : alphaSupplier.getAsInt();
            fraction = alpha / 255f;
            valueText = Math.round(fraction * 100f) + "%";
            description = "Opacity " + valueText + ". Drag up or down to change; tap for exact opacity";
        }
        if (fraction != shownFraction || !valueText.equals(shownValue) || !titleText.equals(shownTitle)) {
            shownFraction = fraction; shownValue = valueText; shownTitle = titleText; invalidate();
        }
        if (!description.equals(described)) { described = description; setContentDescription(description); }
    }

    private float shownFraction = -1;
    private String shownValue = "", shownTitle = "";

    @Override
    protected void onDraw(Canvas canvas) {
        if (shownFraction < 0) sync();
        float w = getWidth(), h = getHeight(), r = DarkChrome.dp(getContext(), 10);
        rect.set(0, 0, w, h);
        canvas.drawRoundRect(rect, r, r, bgPaint);
        canvas.save();
        clipPath.reset();
        clipPath.addRoundRect(rect, r, r, Path.Direction.CW);
        canvas.clipPath(clipPath);
        canvas.drawRect(0, h * (1f - shownFraction), w, h, fillPaint);
        canvas.restore();
        borderPaint.setColor(scrubbing ? DarkChrome.ACCENT : DarkChrome.LINE);
        canvas.drawRoundRect(rect, r, r, borderPaint);
        float cx = w / 2f;
        canvas.drawText(shownTitle, cx, h * 0.36f, subPaint);
        canvas.drawText(shownValue, cx, h * 0.66f, textPaint);
        if (isWidth) canvas.drawText("mm", cx, h * 0.86f, subPaint);
    }
}
