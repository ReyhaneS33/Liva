package com.liva.app.ui.section;

import android.graphics.Paint;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.liva.app.R;
import com.liva.app.data.LivaRepository;
import com.liva.app.model.TaskItem;
import com.liva.app.ui.MainActivity;
import com.liva.app.ui.dialog.TaskFormDialog;
import com.liva.app.util.DateTimeUtils;
import com.liva.app.util.LocaleHelper;
import com.liva.app.util.UiStyleUtils;

import java.util.List;

/**
 * Controller for Feature 2: Daily Task Management.
 */
public class TasksSection {

    private static final String[] STATUS_KEYS = {"all", "today", "pending", "completed"};
    private static final String[] CAT_KEYS = {
            "all", "personal", "work", "study", "health", "shopping", "finance"
    };

    private final MainActivity activity;
    private final LinearLayout statusChipsContainer;
    private final LinearLayout categoryChipsContainer;
    private final LinearLayout tasksListContainer;
    private final View emptyStateView;
    private final EditText etSearch;

    private String selectedStatus = "all";
    private String selectedCategory = "all";
    private String searchQuery = "";

    public TasksSection(MainActivity activity, View root) {
        this.activity = activity;
        this.etSearch = root.findViewById(R.id.et_tasks_search);
        this.statusChipsContainer = root.findViewById(R.id.container_task_status_chips);
        this.categoryChipsContainer = root.findViewById(R.id.container_task_category_chips);
        this.tasksListContainer = root.findViewById(R.id.container_tasks_list);
        this.emptyStateView = root.findViewById(R.id.view_tasks_empty);

        buildFilterChips();
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchQuery = s == null ? "" : s.toString();
                refresh();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    private void buildFilterChips() {
        statusChipsContainer.removeAllViews();
        int[] statusLabels = {
                R.string.filter_all, R.string.filter_today,
                R.string.filter_pending, R.string.filter_completed
        };
        for (int i = 0; i < STATUS_KEYS.length; i++) {
            final String key = STATUS_KEYS[i];
            TextView chip = UiStyleUtils.buildFilterChip(
                    activity, activity.getString(statusLabels[i]), key.equals(selectedStatus));
            chip.setOnClickListener(v -> {
                selectedStatus = key;
                buildFilterChips();
                refresh();
            });
            statusChipsContainer.addView(chip);
        }

        categoryChipsContainer.removeAllViews();
        for (String catKey : CAT_KEYS) {
            String label = "all".equals(catKey)
                    ? activity.getString(R.string.filter_all)
                    : LocaleHelper.getCategoryLabel(activity, catKey);
            TextView chip = UiStyleUtils.buildFilterChip(
                    activity, label, catKey.equals(selectedCategory));
            chip.setOnClickListener(v -> {
                selectedCategory = catKey;
                buildFilterChips();
                refresh();
            });
            categoryChipsContainer.addView(chip);
        }
    }

    public void openNewTaskDialog() {
        TaskFormDialog.show(activity, null, DateTimeUtils.todayIso(), activity::refreshAllSections);
    }

    public void refresh() {
        tasksListContainer.removeAllViews();
        List<TaskItem> items = LivaRepository.getInstance(activity)
                .getTasks(selectedStatus, selectedCategory, searchQuery);

        if (items.isEmpty()) {
            emptyStateView.setVisibility(View.VISIBLE);
            return;
        }
        emptyStateView.setVisibility(View.GONE);

        for (TaskItem task : items) {
            tasksListContainer.addView(buildTaskCard(task));
        }
    }

    private View buildTaskCard(TaskItem task) {
        LinearLayout card = new LinearLayout(activity);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.TOP);
        card.setBackgroundResource(R.drawable.bg_card_clickable);
        int pad = UiStyleUtils.dp(activity, 14);
        card.setPaddingRelative(pad, pad, pad, pad);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        lp.bottomMargin = UiStyleUtils.dp(activity, 10);
        card.setLayoutParams(lp);

        // Checkbox icon
        ImageView ivCheck = new ImageView(activity);
        int chkSize = UiStyleUtils.dp(activity, 26);
        LinearLayout.LayoutParams chkLp = new LinearLayout.LayoutParams(chkSize, chkSize);
        chkLp.topMargin = UiStyleUtils.dp(activity, 2);
        chkLp.setMarginEnd(UiStyleUtils.dp(activity, 12));
        ivCheck.setLayoutParams(chkLp);
        ivCheck.setImageResource(task.completed ? R.drawable.ic_check_circle : R.drawable.ic_circle_outline);
        ivCheck.setOnClickListener(v -> {
            LivaRepository.getInstance(activity).setTaskCompleted(task.id, !task.completed);
            activity.refreshAllSections();
        });
        card.addView(ivCheck);

        // Center body
        LinearLayout center = new LinearLayout(activity);
        center.setOrientation(LinearLayout.VERTICAL);
        center.setLayoutParams(new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView tvTitle = new TextView(activity);
        tvTitle.setText(task.title);
        tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
        tvTitle.setTypeface(null, android.graphics.Typeface.BOLD);
        tvTitle.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
        tvTitle.setTextColor(activity.getColor(
                task.completed ? R.color.liva_text_muted : R.color.liva_text_primary));
        if (task.completed) {
            tvTitle.setPaintFlags(tvTitle.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
        }
        center.addView(tvTitle);

        if (task.description != null && !task.description.isEmpty()) {
            TextView tvDesc = new TextView(activity);
            tvDesc.setText(task.description);
            tvDesc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
            tvDesc.setTextColor(activity.getColor(R.color.liva_text_secondary));
            tvDesc.setMaxLines(2);
            tvDesc.setEllipsize(TextUtils.TruncateAt.END);
            tvDesc.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
            LinearLayout.LayoutParams descLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            descLp.topMargin = UiStyleUtils.dp(activity, 3);
            tvDesc.setLayoutParams(descLp);
            center.addView(tvDesc);
        }

        // Metadata badges row
        LinearLayout badgesRow = new LinearLayout(activity);
        badgesRow.setOrientation(LinearLayout.HORIZONTAL);
        badgesRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams brLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        brLp.topMargin = UiStyleUtils.dp(activity, 8);
        badgesRow.setLayoutParams(brLp);

        int catColor = activity.getColor(LocaleHelper.getCategoryColorRes(task.category));
        TextView tvCatBadge = new TextView(activity);
        tvCatBadge.setText(LocaleHelper.getCategoryLabel(activity, task.category));
        tvCatBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
        tvCatBadge.setTypeface(null, android.graphics.Typeface.BOLD);
        tvCatBadge.setTextColor(catColor);
        tvCatBadge.setPaddingRelative(
                UiStyleUtils.dp(activity, 8), UiStyleUtils.dp(activity, 2),
                UiStyleUtils.dp(activity, 8), UiStyleUtils.dp(activity, 2));
        tvCatBadge.setBackground(UiStyleUtils.makeRoundedRect(
                activity, (catColor & 0x00FFFFFF) | 0x22000000, 7f, 0));
        LinearLayout.LayoutParams cbLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        cbLp.setMarginEnd(UiStyleUtils.dp(activity, 8));
        tvCatBadge.setLayoutParams(cbLp);
        badgesRow.addView(tvCatBadge);

        String dateLabel = DateTimeUtils.formatShortDate(activity, task.dueDate);
        if (task.dueTime != null && !task.dueTime.isEmpty()) {
            dateLabel += " • " + DateTimeUtils.formatTime(activity, task.dueTime);
        }
        dateLabel += " • " + LocaleHelper.getPriorityShortLabel(activity, task.priority);
        if (task.hasReminder) {
            dateLabel += " 🔔";
        }
        TextView tvDate = new TextView(activity);
        tvDate.setText(dateLabel);
        tvDate.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        tvDate.setTextColor(activity.getColor(R.color.liva_text_secondary));
        badgesRow.addView(tvDate);

        center.addView(badgesRow);
        card.addView(center);

        // Delete button
        ImageButton btnDelete = new ImageButton(activity);
        int delSize = UiStyleUtils.dp(activity, 34);
        LinearLayout.LayoutParams delLp = new LinearLayout.LayoutParams(delSize, delSize);
        delLp.setMarginStart(UiStyleUtils.dp(activity, 6));
        btnDelete.setLayoutParams(delLp);
        btnDelete.setBackgroundResource(R.drawable.bg_icon_circle);
        btnDelete.setImageResource(R.drawable.ic_delete);
        int iconPad = UiStyleUtils.dp(activity, 7);
        btnDelete.setPadding(iconPad, iconPad, iconPad, iconPad);
        btnDelete.setOnClickListener(v -> UiStyleUtils.confirmDeleteIfNeeded(activity, task.title, () -> {
            LivaRepository.getInstance(activity).deleteTask(task.id);
            Toast.makeText(activity, R.string.task_deleted, Toast.LENGTH_SHORT).show();
            activity.refreshAllSections();
        }));
        card.addView(btnDelete);

        card.setOnClickListener(v ->
                TaskFormDialog.show(activity, task, task.dueDate, activity::refreshAllSections));

        return card;
    }
}
