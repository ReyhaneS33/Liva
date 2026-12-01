package com.liva.app.ui.view;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

import com.liva.app.util.LocaleHelper;

/**
 * Custom animated circular completion progress ring displayed on the Home Dashboard.
 */
public class ProgressRingView extends View {

    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint progressPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF arcBounds = new RectF();

    private float animatedFraction = 0f;
    private int targetPercent = 0;
    private ValueAnimator animator;

    public ProgressRingView(Context context) {
        super(context);
        init(context);
    }

    public ProgressRingView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public ProgressRingView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(Context context) {
        float strokePx = dpToPx(context, 7.5f);

        trackPaint.setStyle(Paint.Style.STROKE);
        trackPaint.setStrokeWidth(strokePx);
        trackPaint.setColor(Color.argb(65, 255, 255, 255));

        progressPaint.setStyle(Paint.Style.STROKE);
        progressPaint.setStrokeWidth(strokePx);
        progressPaint.setStrokeCap(Paint.Cap.ROUND);
        progressPaint.setColor(Color.WHITE);

        textPaint.setColor(Color.WHITE);
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setFakeBoldText(true);
        textPaint.setTextSize(spToPx(context, 16f));
    }

    public void setProgressFraction(float fraction, boolean animate) {
        float clamped = Math.max(0f, Math.min(1f, fraction));
        targetPercent = Math.round(clamped * 100f);

        if (animator != null && animator.isRunning()) {
            animator.cancel();
        }

        if (animate) {
            animator = ValueAnimator.ofFloat(animatedFraction, clamped);
            animator.setDuration(480);
            animator.setInterpolator(new DecelerateInterpolator());
            animator.addUpdateListener(a -> {
                animatedFraction = (float) a.getAnimatedValue();
                invalidate();
            });
            animator.start();
        } else {
            animatedFraction = clamped;
            invalidate();
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        float pad = progressPaint.getStrokeWidth() * 0.85f;
        float size = Math.min(w, h) - (pad * 2f);
        float left = (w - size) / 2f;
        float top = (h - size) / 2f;
        arcBounds.set(left, top, left + size, top + size);

        canvas.drawOval(arcBounds, trackPaint);
        if (animatedFraction > 0.005f) {
            canvas.drawArc(arcBounds, -90f, 360f * animatedFraction, false, progressPaint);
        }

        boolean persian = LocaleHelper.isPersian(getContext());
        int displayPct = Math.round(animatedFraction * 100f);
        if (! (animator != null && animator.isRunning())) {
            displayPct = targetPercent;
        }
        String label = persian
                ? (LocaleHelper.localizeDigits(String.valueOf(displayPct), true) + "٪")
                : (displayPct + "%");

        Paint.FontMetrics fm = textPaint.getFontMetrics();
        float textY = (h / 2f) - ((fm.ascent + fm.descent) / 2f);
        canvas.drawText(label, w / 2f, textY, textPaint);
    }

    private static float dpToPx(Context ctx, float dp) {
        return TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, dp, ctx.getResources().getDisplayMetrics());
    }

    private static float spToPx(Context ctx, float sp) {
        return TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_SP, sp, ctx.getResources().getDisplayMetrics());
    }
}
