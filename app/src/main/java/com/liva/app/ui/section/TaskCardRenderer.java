package com.liva.app.ui.section;

import android.content.Context;
import android.graphics.Paint;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.liva.app.R;
import com.liva.app.model.TaskItem;
import com.liva.app.util.DateTimeUtils;
import com.liva.app.util.LocaleHelper;
import com.liva.app.util.UiStyleUtils;

/**
 * Shared task card renderer used in both the Tasks tab and the Home tab:
 * - Vertical rounded colored bar indicating Task Type (Daily Task / Assignment / Exam)
 * - Completion toggle checkbox
 * - Task title, optional description, type badge, priority/category, due date/time
 * - 3-dot ("⋮") action button for Edit and Delete (replacing trash icon)
 */
public final class TaskCardRenderer {

    public interface TaskCardCallbacks {
        void onToggleCompleted(TaskItem item);
        void onEditTask(TaskItem item);
        void onDeleteTask(TaskItem item);
    }

    private TaskCardRenderer() {
    }

    public static int resolveTaskTypeColor(Context ctx, String taskType) {
        return ctx.getColor(LocaleHelper.getTaskTypeColorRes(taskType));
    }

    public static LinearLayout buildTaskCard(
            Context ctx,
            TaskItem item,
            boolean compactMode,
            TaskCardCallbacks callbacks) {

        boolean isFa = LocaleHelper.isPersian(ctx);
        int typeColor = resolveTaskTypeColor(ctx, item.taskType);

        LinearLayout card = new LinearLayout(ctx);
        LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        cardLp.bottomMargin = UiStyleUtils.dp(ctx, compactMode ? 8 : 10);
        card.setLayoutParams(cardLp);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setBackgroundResource(R.drawable.bg_card_clickable);
        int padH = UiStyleUtils.dp(ctx, 13);
        int padV = UiStyleUtils.dp(ctx, compactMode ? 11 : 13);
        card.setPaddingRelative(padH, padV, UiStyleUtils.dp(ctx, 10), padV);
        card.setOnClickListener(v -> callbacks.onEditTask(item));

        // Vertical Rounded Colored Bar (matching the accent bar style requested by the user)
        View typeBar = new View(ctx);
        LinearLayout.LayoutParams barLp = new LinearLayout.LayoutParams(
                UiStyleUtils.dp(ctx, 4.5f),
                LinearLayout.LayoutParams.MATCH_PARENT
        );
        barLp.topMargin = UiStyleUtils.dp(ctx, 2);
        barLp.bottomMargin = UiStyleUtils.dp(ctx, 2);
        barLp.setMarginEnd(UiStyleUtils.dp(ctx, 11));
        typeBar.setLayoutParams(barLp);
        typeBar.setMinimumHeight(UiStyleUtils.dp(ctx, compactMode ? 36 : 44));
        typeBar.setBackground(UiStyleUtils.makeRoundedRect(ctx, typeColor, 4f, 0));
        card.addView(typeBar);

        // Completion checkbox
        ImageView checkBtn = new ImageView(ctx);
        int checkSize = UiStyleUtils.dp(ctx, 24);
        LinearLayout.LayoutParams checkLp = new LinearLayout.LayoutParams(checkSize, checkSize);
        checkLp.setMarginEnd(UiStyleUtils.dp(ctx, 11));
        checkBtn.setLayoutParams(checkLp);
        checkBtn.setImageResource(item.completed
                ? R.drawable.ic_check_circle
                : R.drawable.ic_circle_outline);
        checkBtn.setOnClickListener(v -> callbacks.onToggleCompleted(item));
        card.addView(checkBtn);

        // Center text column
        LinearLayout contentCol = new LinearLayout(ctx);
        contentCol.setLayoutParams(new LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
        ));
        contentCol.setOrientation(LinearLayout.VERTICAL);

        TextView titleTv = new TextView(ctx);
        titleTv.setText(LocaleHelper.localizeDigits(item.title, isFa));
        titleTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, compactMode ? 14.5f : 15f);
        titleTv.setTypeface(null, android.graphics.Typeface.BOLD);
        titleTv.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
        if (item.completed) {
            titleTv.setTextColor(ctx.getColor(R.color.liva_text_muted));
            titleTv.setPaintFlags(titleTv.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
        } else {
            titleTv.setTextColor(ctx.getColor(R.color.liva_text_primary));
        }
        contentCol.addView(titleTv);

        if (!compactMode && !TextUtils.isEmpty(item.description)) {
            TextView descTv = new TextView(ctx);
            descTv.setText(LocaleHelper.localizeDigits(item.description, isFa));
            descTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
            descTv.setTextColor(ctx.getColor(R.color.liva_text_secondary));
            descTv.setMaxLines(2);
            descTv.setEllipsize(TextUtils.TruncateAt.END);
            descTv.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
            LinearLayout.LayoutParams descLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            descLp.topMargin = UiStyleUtils.dp(ctx, 3);
            descTv.setLayoutParams(descLp);
            contentCol.addView(descTv);
        }

        // Metadata row: Task Type Badge + Priority + Due Date/Time
        LinearLayout metaRow = new LinearLayout(ctx);
        LinearLayout.LayoutParams metaLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        metaLp.topMargin = UiStyleUtils.dp(ctx, 6);
        metaRow.setLayoutParams(metaLp);
        metaRow.setOrientation(LinearLayout.HORIZONTAL);
        metaRow.setGravity(Gravity.CENTER_VERTICAL);

        // Task Type Badge (Daily Task / Assignment / Exam)
        TextView typeBadge = new TextView(ctx);
        typeBadge.setText(LocaleHelper.getTaskTypeLabel(ctx, item.taskType));
        typeBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
        typeBadge.setTextColor(typeColor);
        typeBadge.setTypeface(null, android.graphics.Typeface.BOLD);
        typeBadge.setPaddingRelative(
                UiStyleUtils.dp(ctx, 8),
                UiStyleUtils.dp(ctx, 2),
                UiStyleUtils.dp(ctx, 8),
                UiStyleUtils.dp(ctx, 2)
        );
        typeBadge.setBackground(UiStyleUtils.makeRoundedRect(ctx, (typeColor & 0x00FFFFFF) | 0x22000000, 8f, 0));
        LinearLayout.LayoutParams tbLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        tbLp.setMarginEnd(UiStyleUtils.dp(ctx, 6));
        typeBadge.setLayoutParams(tbLp);
        metaRow.addView(typeBadge);

        if (!compactMode) {
            int priColor = resolvePriorityColor(ctx, item.priority);
            TextView priBadge = new TextView(ctx);
            priBadge.setText(LocaleHelper.getPriorityShortLabel(ctx, item.priority));
            priBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
            priBadge.setTextColor(priColor);
            priBadge.setTypeface(null, android.graphics.Typeface.BOLD);
            priBadge.setPaddingRelative(
                    UiStyleUtils.dp(ctx, 7),
                    UiStyleUtils.dp(ctx, 2),
                    UiStyleUtils.dp(ctx, 7),
                    UiStyleUtils.dp(ctx, 2)
            );
            priBadge.setBackground(UiStyleUtils.makeRoundedRect(ctx, (priColor & 0x00FFFFFF) | 0x1E000000, 8f, 0));
            LinearLayout.LayoutParams pbLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            pbLp.setMarginEnd(UiStyleUtils.dp(ctx, 6));
            priBadge.setLayoutParams(pbLp);
            metaRow.addView(priBadge);
        }

        if (!TextUtils.isEmpty(item.dueDate)) {
            boolean overdue = !item.completed && item.dueDate.compareTo(DateTimeUtils.todayIso()) < 0;
            String dateStr = DateTimeUtils.formatShortDate(ctx, item.dueDate);
            if (!TextUtils.isEmpty(item.dueTime)) {
                dateStr += " · " + DateTimeUtils.formatTime(ctx, item.dueTime);
            }
            TextView dueTv = new TextView(ctx);
            dueTv.setText(dateStr);
            dueTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
            dueTv.setMaxLines(1);
            dueTv.setEllipsize(TextUtils.TruncateAt.END);
            dueTv.setTextColor(overdue
                    ? ctx.getColor(R.color.liva_danger)
                    : ctx.getColor(R.color.liva_text_secondary));
            if (overdue) {
                dueTv.setTypeface(null, android.graphics.Typeface.BOLD);
            }
            metaRow.addView(dueTv);
        }

        contentCol.addView(metaRow);
        card.addView(contentCol);

        // 3-Dot More Options Menu (Edit / Delete) instead of Trash icon
        ImageButton moreBtn = UiStyleUtils.buildMoreOptionsButton(
                ctx,
                () -> callbacks.onEditTask(item),
                () -> callbacks.onDeleteTask(item)
        );
        card.addView(moreBtn);

        return card;
    }

    private static int resolvePriorityColor(Context ctx, int priority) {
        if (priority >= 3) {
            return ctx.getColor(R.color.liva_danger);
        } else if (priority <= 1) {
            return ctx.getColor(R.color.liva_success);
        }
        return ctx.getColor(R.color.liva_warning);
    }
}
