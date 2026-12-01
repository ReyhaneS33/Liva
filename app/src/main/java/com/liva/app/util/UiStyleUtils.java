package com.liva.app.util;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.liva.app.R;
import com.liva.app.data.UserPreferences;

/**
 * Shared UI styling utilities for chips, rounded badges, avatars, and delete confirmations.
 */
public final class UiStyleUtils {

    public static final int[] AVATAR_PALETTE_COLORS = {
            0xFF0D9488, // Teal
            0xFF4F46E5, // Indigo
            0xFF2563EB, // Blue
            0xFF059669, // Emerald
            0xFFD97706, // Amber
            0xFFDB2777  // Rose
    };

    public static final int[] NOTE_TINT_COLOR_RES = {
            R.color.note_tint_0,
            R.color.note_tint_1,
            R.color.note_tint_2,
            R.color.note_tint_3,
            R.color.note_tint_4,
            R.color.note_tint_5
    };

    private UiStyleUtils() {
    }

    public static int dp(Context ctx, float dpValue) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                dpValue,
                ctx.getResources().getDisplayMetrics()
        ));
    }

    public static GradientDrawable makeCircle(int fillColor, int strokePx, int strokeColor) {
        GradientDrawable gd = new GradientDrawable();
        gd.setShape(GradientDrawable.OVAL);
        gd.setColor(fillColor);
        if (strokePx > 0) {
            gd.setStroke(strokePx, strokeColor);
        }
        return gd;
    }

    public static GradientDrawable makeRoundedRect(Context ctx, int fillColor, float radiusDp, int strokeColor) {
        GradientDrawable gd = new GradientDrawable();
        gd.setShape(GradientDrawable.RECTANGLE);
        gd.setColor(fillColor);
        gd.setCornerRadius(dp(ctx, radiusDp));
        if (strokeColor != 0) {
            gd.setStroke(dp(ctx, 1f), strokeColor);
        }
        return gd;
    }

    public static TextView buildFilterChip(Context ctx, String text, boolean selected) {
        TextView tv = new TextView(ctx);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                dp(ctx, 34)
        );
        lp.setMarginEnd(dp(ctx, 8));
        tv.setLayoutParams(lp);
        tv.setGravity(Gravity.CENTER);
        tv.setPaddingRelative(dp(ctx, 14), 0, dp(ctx, 14), 0);
        tv.setText(text);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        styleChipState(ctx, tv, selected);
        return tv;
    }

    public static void styleChipState(Context ctx, TextView chip, boolean selected) {
        if (selected) {
            chip.setBackgroundResource(R.drawable.bg_chip_selected);
            chip.setTextColor(ctx.getColor(R.color.liva_on_primary));
            chip.setTypeface(null, android.graphics.Typeface.BOLD);
        } else {
            chip.setBackgroundResource(R.drawable.bg_chip_unselected);
            chip.setTextColor(ctx.getColor(R.color.liva_text_secondary));
            chip.setTypeface(null, android.graphics.Typeface.NORMAL);
        }
    }

    public static void confirmDeleteIfNeeded(
            Context ctx,
            String itemLabel,
            Runnable onConfirm) {
        UserPreferences prefs = new UserPreferences(ctx);
        if (!prefs.isConfirmDeleteEnabled()) {
            onConfirm.run();
            return;
        }
        String safeLabel = (itemLabel == null || itemLabel.trim().isEmpty())
                ? ctx.getString(R.string.app_name)
                : itemLabel.trim();
        new AlertDialog.Builder(ctx, R.style.Theme_Liva_Dialog)
                .setTitle(R.string.confirm_delete_title)
                .setMessage(ctx.getString(R.string.confirm_delete_msg, safeLabel))
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_delete, (d, w) -> onConfirm.run())
                .show();
    }

    public static int getAvatarColor(int index) {
        int safe = Math.abs(index) % AVATAR_PALETTE_COLORS.length;
        return AVATAR_PALETTE_COLORS[safe];
    }
}
