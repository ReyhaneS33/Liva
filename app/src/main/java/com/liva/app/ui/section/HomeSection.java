package com.liva.app.ui.section;

import android.content.Intent;
import android.graphics.Paint;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.liva.app.R;
import com.liva.app.data.LivaRepository;
import com.liva.app.data.UserPreferences;
import com.liva.app.model.CalendarEvent;
import com.liva.app.model.TaskItem;
import com.liva.app.model.UserProfile;
import com.liva.app.ui.MainActivity;
import com.liva.app.ui.NoteEditorActivity;
import com.liva.app.ui.ProfileActivity;
import com.liva.app.ui.SettingsActivity;
import com.liva.app.ui.dialog.EventFormDialog;
import com.liva.app.ui.dialog.TaskFormDialog;
import com.liva.app.ui.view.ProgressRingView;
import com.liva.app.util.DateTimeUtils;
import com.liva.app.util.LocaleHelper;
import com.liva.app.util.UiStyleUtils;

import java.util.Calendar;
import java.util.List;

/**
 * Controller for Feature 1: Home Dashboard.
 */
public class HomeSection {

    private final MainActivity activity;
    private final View root;

    private final TextView tvGreeting;
    private final TextView tvDatePrimary;
    private final TextView tvDateSecondary;
    private final TextView tvProgressSubtitle;
    private final TextView tvGoalBadge;
    private final ProgressRingView progressRing;

    private final TextView tvStatTasks;
    private final TextView tvStatNotes;
    private final TextView tvStatEvents;
    private final TextView tvStatFiles;

    private final LinearLayout containerTodayTasks;
    private final LinearLayout containerUpcomingEvents;

    public HomeSection(MainActivity activity, View root) {
        this.activity = activity;
        this.root = root;

        tvGreeting = root.findViewById(R.id.tv_home_greeting);
        tvDatePrimary = root.findViewById(R.id.tv_home_date_primary);
        tvDateSecondary = root.findViewById(R.id.tv_home_date_secondary);
        tvProgressSubtitle = root.findViewById(R.id.tv_home_progress_subtitle);
        tvGoalBadge = root.findViewById(R.id.tv_home_goal_badge);
        progressRing = root.findViewById(R.id.ring_home_progress);

        tvStatTasks = root.findViewById(R.id.tv_stat_tasks_count);
        tvStatNotes = root.findViewById(R.id.tv_stat_notes_count);
        tvStatEvents = root.findViewById(R.id.tv_stat_events_count);
        tvStatFiles = root.findViewById(R.id.tv_stat_files_count);

        containerTodayTasks = root.findViewById(R.id.container_home_today_tasks);
        containerUpcomingEvents = root.findViewById(R.id.container_home_upcoming_events);

        bindNavigationActions();
    }

    private void bindNavigationActions() {
        root.findViewById(R.id.card_stat_tasks).setOnClickListener(
                v -> activity.switchTab(MainActivity.TAB_TASKS));
        root.findViewById(R.id.card_stat_notes).setOnClickListener(
                v -> activity.switchTab(MainActivity.TAB_NOTES));
        root.findViewById(R.id.card_stat_events).setOnClickListener(
                v -> activity.switchTab(MainActivity.TAB_CALENDAR));
        root.findViewById(R.id.card_stat_files).setOnClickListener(
                v -> activity.switchTab(MainActivity.TAB_FILES));

        root.findViewById(R.id.btn_quick_task).setOnClickListener(
                v -> TaskFormDialog.show(activity, null, DateTimeUtils.todayIso(), activity::refreshAllSections));
        root.findViewById(R.id.btn_quick_note).setOnClickListener(
                v -> activity.startActivity(new Intent(activity, NoteEditorActivity.class)));
        root.findViewById(R.id.btn_quick_event).setOnClickListener(
                v -> EventFormDialog.show(activity, null, DateTimeUtils.todayIso(), activity::refreshAllSections));
        root.findViewById(R.id.btn_quick_files).setOnClickListener(
                v -> activity.switchTab(MainActivity.TAB_FILES));
        root.findViewById(R.id.btn_quick_profile).setOnClickListener(
                v -> activity.startActivity(new Intent(activity, ProfileActivity.class)));
        root.findViewById(R.id.btn_quick_settings).setOnClickListener(
                v -> activity.startActivity(new Intent(activity, SettingsActivity.class)));

        root.findViewById(R.id.btn_home_view_all_tasks).setOnClickListener(
                v -> activity.switchTab(MainActivity.TAB_TASKS));
        root.findViewById(R.id.btn_home_view_all_events).setOnClickListener(
                v -> activity.switchTab(MainActivity.TAB_CALENDAR));
    }

    public void refresh(boolean animateRing) {
        LivaRepository repo = LivaRepository.getInstance(activity);
        UserPreferences prefs = new UserPreferences(activity);
        UserProfile profile = prefs.getUserProfile();

        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        String baseGreeting = activity.getString(DateTimeUtils.getGreetingStringRes(hour));
        if (profile.fullName != null && !profile.fullName.trim().isEmpty()) {
            tvGreeting.setText(activity.getString(R.string.greeting_with_name, baseGreeting, profile.fullName.trim()));
        } else {
            tvGreeting.setText(baseGreeting);
        }

        String todayIso = DateTimeUtils.todayIso();
        tvDatePrimary.setText(DateTimeUtils.formatFullDate(activity, todayIso));
        tvDateSecondary.setText(DateTimeUtils.formatSecondaryCalendarHint(activity, todayIso));

        int[] taskCounts = repo.getTaskCounts(); // [total, completed, pending]
        int totalTasks = taskCounts[0];
        int completedTasks = taskCounts[1];
        int pendingTasks = taskCounts[2];

        float ratio = totalTasks == 0 ? 0f : ((float) completedTasks / (float) totalTasks);
        progressRing.setProgressFraction(ratio, animateRing);

        if (totalTasks == 0) {
            tvProgressSubtitle.setText(R.string.home_no_tasks_yet);
        } else if (pendingTasks == 0) {
            tvProgressSubtitle.setText(R.string.home_all_done);
        } else {
            tvProgressSubtitle.setText(activity.getString(
                    R.string.home_tasks_progress_fmt,
                    LocaleHelper.formatNumber(activity, completedTasks),
                    LocaleHelper.formatNumber(activity, totalTasks)
            ));
        }

        tvGoalBadge.setText(activity.getString(
                R.string.home_daily_goal_fmt,
                LocaleHelper.formatNumber(activity, profile.dailyTaskGoal)
        ));

        tvStatTasks.setText(LocaleHelper.formatNumber(activity, pendingTasks));
        tvStatNotes.setText(LocaleHelper.formatNumber(activity, repo.getNotesCount()));
        tvStatEvents.setText(LocaleHelper.formatNumber(activity, repo.getUpcomingEventsCount()));
        long[] fileStats = repo.getFilesCountAndBytes();
        tvStatFiles.setText(LocaleHelper.formatNumber(activity, fileStats[0]));

        renderTodayTasksPreview(repo);
        renderUpcomingEventsPreview(repo);
    }

    private void renderTodayTasksPreview(LivaRepository repo) {
        containerTodayTasks.removeAllViews();
        List<TaskItem> pending = repo.getTasks("pending", null, null);
        if (pending.isEmpty()) {
            containerTodayTasks.addView(buildEmptyInfoRow(activity.getString(R.string.home_empty_today_tasks)));
            return;
        }
        int count = Math.min(4, pending.size());
        for (int i = 0; i < count; i++) {
            TaskItem item = pending.get(i);
            containerTodayTasks.addView(buildCompactTaskRow(item));
        }
    }

    private View buildCompactTaskRow(TaskItem task) {
        LinearLayout row = new LinearLayout(activity);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackgroundResource(R.drawable.bg_card_clickable);
        int p = UiStyleUtils.dp(activity, 13);
        row.setPaddingRelative(p, p, p, p);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        lp.bottomMargin = UiStyleUtils.dp(activity, 8);
        row.setLayoutParams(lp);

        ImageView ivCheck = new ImageView(activity);
        int iconSize = UiStyleUtils.dp(activity, 24);
        LinearLayout.LayoutParams checkLp = new LinearLayout.LayoutParams(iconSize, iconSize);
        checkLp.setMarginEnd(UiStyleUtils.dp(activity, 12));
        ivCheck.setLayoutParams(checkLp);
        ivCheck.setImageResource(task.completed ? R.drawable.ic_check_circle : R.drawable.ic_circle_outline);
        ivCheck.setOnClickListener(v -> {
            LivaRepository.getInstance(activity).setTaskCompleted(task.id, !task.completed);
            activity.refreshAllSections();
        });
        row.addView(ivCheck);

        LinearLayout textCol = new LinearLayout(activity);
        textCol.setOrientation(LinearLayout.VERTICAL);
        textCol.setLayoutParams(new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView tvTitle = new TextView(activity);
        tvTitle.setText(task.title);
        tvTitle.setTextColor(activity.getColor(R.color.liva_text_primary));
        tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        tvTitle.setTypeface(null, android.graphics.Typeface.BOLD);
        tvTitle.setMaxLines(1);
        tvTitle.setEllipsize(TextUtils.TruncateAt.END);
        tvTitle.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
        if (task.completed) {
            tvTitle.setPaintFlags(tvTitle.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
        }
        textCol.addView(tvTitle);

        String sub = LocaleHelper.getCategoryLabel(activity, task.category)
                + " • " + DateTimeUtils.formatShortDate(activity, task.dueDate);
        if (task.dueTime != null && !task.dueTime.isEmpty()) {
            sub += " • " + DateTimeUtils.formatTime(activity, task.dueTime);
        }
        TextView tvSub = new TextView(activity);
        tvSub.setText(sub);
        tvSub.setTextColor(activity.getColor(R.color.liva_text_secondary));
        tvSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        tvSub.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
        textCol.addView(tvSub);

        row.addView(textCol);

        View dot = new View(activity);
        int dotSize = UiStyleUtils.dp(activity, 9);
        LinearLayout.LayoutParams dotLp = new LinearLayout.LayoutParams(dotSize, dotSize);
        dotLp.setMarginStart(UiStyleUtils.dp(activity, 8));
        dot.setLayoutParams(dotLp);
        dot.setBackground(UiStyleUtils.makeCircle(
                activity.getColor(LocaleHelper.getCategoryColorRes(task.category)), 0, 0));
        row.addView(dot);

        row.setOnClickListener(v ->
                TaskFormDialog.show(activity, task, task.dueDate, activity::refreshAllSections));
        return row;
    }

    private void renderUpcomingEventsPreview(LivaRepository repo) {
        containerUpcomingEvents.removeAllViews();
        List<CalendarEvent> events = repo.getUpcomingEvents(3);
        if (events.isEmpty()) {
            containerUpcomingEvents.addView(buildEmptyInfoRow(activity.getString(R.string.home_empty_upcoming_events)));
            return;
        }
        for (CalendarEvent ev : events) {
            LinearLayout row = new LinearLayout(activity);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackgroundResource(R.drawable.bg_card_clickable);
            int p = UiStyleUtils.dp(activity, 13);
            row.setPaddingRelative(p, p, p, p);

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            lp.bottomMargin = UiStyleUtils.dp(activity, 8);
            row.setLayoutParams(lp);

            View accentBar = new View(activity);
            LinearLayout.LayoutParams barLp = new LinearLayout.LayoutParams(
                    UiStyleUtils.dp(activity, 4), UiStyleUtils.dp(activity, 36));
            barLp.setMarginEnd(UiStyleUtils.dp(activity, 12));
            accentBar.setLayoutParams(barLp);
            accentBar.setBackground(UiStyleUtils.makeRoundedRect(
                    activity, activity.getColor(R.color.liva_primary), 3f, 0));
            row.addView(accentBar);

            LinearLayout col = new LinearLayout(activity);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setLayoutParams(new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            TextView tvTitle = new TextView(activity);
            tvTitle.setText(ev.title);
            tvTitle.setTextColor(activity.getColor(R.color.liva_text_primary));
            tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
            tvTitle.setTypeface(null, android.graphics.Typeface.BOLD);
            tvTitle.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
            col.addView(tvTitle);

            String meta = DateTimeUtils.formatShortDate(activity, ev.eventDate)
                    + " • " + DateTimeUtils.formatTime(activity, ev.startTime);
            if (ev.location != null && !ev.location.isEmpty()) {
                meta += " • " + ev.location;
            }
            TextView tvMeta = new TextView(activity);
            tvMeta.setText(meta);
            tvMeta.setTextColor(activity.getColor(R.color.liva_text_secondary));
            tvMeta.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
            tvMeta.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
            col.addView(tvMeta);

            row.addView(col);
            row.setOnClickListener(v ->
                    EventFormDialog.show(activity, ev, ev.eventDate, activity::refreshAllSections));
            containerUpcomingEvents.addView(row);
        }
    }

    private View buildEmptyInfoRow(String message) {
        TextView tv = new TextView(activity);
        tv.setBackgroundResource(R.drawable.bg_card);
        int p = UiStyleUtils.dp(activity, 16);
        tv.setPaddingRelative(p, p, p, p);
        tv.setText(message);
        tv.setTextColor(activity.getColor(R.color.liva_text_secondary));
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        tv.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
        return tv;
    }
}
