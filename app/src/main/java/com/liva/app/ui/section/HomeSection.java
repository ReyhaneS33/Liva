package com.liva.app.ui.section;

import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.liva.app.R;
import com.liva.app.data.LivaRepository;
import com.liva.app.data.UserPreferences;
import com.liva.app.model.CalendarEvent;
import com.liva.app.model.TaskItem;
import com.liva.app.model.UserProfile;
import com.liva.app.ui.MainActivity;
import com.liva.app.ui.dialog.EventFormDialog;
import com.liva.app.ui.dialog.TaskFormDialog;
import com.liva.app.ui.view.ProgressRingView;
import com.liva.app.util.DateTimeUtils;
import com.liva.app.util.JalaliCalendar;
import com.liva.app.util.LocaleHelper;
import com.liva.app.util.UiStyleUtils;

import java.util.Calendar;
import java.util.List;
import java.util.Set;

/**
 * Home dashboard controller:
 * - Hero overview card with animated daily progress ring
 * - 4 summary stat cards (Pending Tasks, Assignments & Exams, Saved Notes, Weekly Classes)
 * - Interactive Monthly Calendar embedded right inside Home (Jalali Shamsi in Persian, Gregorian in English)
 * - Today's Tasks with task-type colored vertical accent bar + 3-dot Edit/Delete menu
 * - Quick Access shortcuts (New Task, New Note, New Class)
 * - ("Upcoming Schedule" / "برنامه‌های پیش‌رو" removed per user request)
 */
public final class HomeSection implements TaskCardRenderer.TaskCardCallbacks {

    private final MainActivity activity;

    private final TextView tvGreeting;
    private final TextView tvDatePrimary;
    private final TextView tvDateSecondary;
    private final TextView tvProgressSubtitle;
    private final ProgressRingView ringProgress;

    private final TextView tvStatTasks;
    private final TextView tvStatExams;
    private final TextView tvStatNotes;
    private final TextView tvStatClasses;

    // Embedded Calendar views
    private final TextView tvCalMonthTitle;
    private final LinearLayout containerCalWeekdays;
    private final LinearLayout containerCalGrid;
    private final TextView tvCalSelectedDay;
    private final LinearLayout containerCalDayEvents;

    private final LinearLayout containerTodayTasks;

    private boolean calendarUsesJalali;
    private int displayedYear;
    private int displayedMonth1Based;
    private String selectedIsoDate;

    public HomeSection(MainActivity activity, View root) {
        this.activity = activity;

        tvGreeting = root.findViewById(R.id.tv_home_greeting);
        tvDatePrimary = root.findViewById(R.id.tv_home_date_primary);
        tvDateSecondary = root.findViewById(R.id.tv_home_date_secondary);
        tvProgressSubtitle = root.findViewById(R.id.tv_home_progress_subtitle);
        ringProgress = root.findViewById(R.id.ring_home_progress);

        tvStatTasks = root.findViewById(R.id.tv_stat_tasks_count);
        tvStatExams = root.findViewById(R.id.tv_stat_exams_count);
        tvStatNotes = root.findViewById(R.id.tv_stat_notes_count);
        tvStatClasses = root.findViewById(R.id.tv_stat_classes_count);

        tvCalMonthTitle = root.findViewById(R.id.tv_cal_month_title);
        containerCalWeekdays = root.findViewById(R.id.container_cal_weekdays);
        containerCalGrid = root.findViewById(R.id.container_cal_grid);
        tvCalSelectedDay = root.findViewById(R.id.tv_cal_selected_day);
        containerCalDayEvents = root.findViewById(R.id.container_cal_day_events);

        containerTodayTasks = root.findViewById(R.id.container_home_today_tasks);

        resetCalendarToToday();

        // Stat card navigation
        root.findViewById(R.id.card_stat_tasks).setOnClickListener(v -> activity.selectTab(MainActivity.TAB_TASKS));
        root.findViewById(R.id.card_stat_exams).setOnClickListener(v -> activity.selectTab(MainActivity.TAB_TASKS));
        root.findViewById(R.id.card_stat_notes).setOnClickListener(v -> activity.selectTab(MainActivity.TAB_NOTES));
        root.findViewById(R.id.card_stat_classes).setOnClickListener(v -> activity.selectTab(MainActivity.TAB_SCHEDULE));

        root.findViewById(R.id.btn_home_view_all_tasks).setOnClickListener(v -> activity.selectTab(MainActivity.TAB_TASKS));

        // Embedded Calendar controls
        ImageButton btnPrevMonth = root.findViewById(R.id.btn_cal_prev_month);
        ImageButton btnNextMonth = root.findViewById(R.id.btn_cal_next_month);
        TextView btnCalToday = root.findViewById(R.id.btn_cal_today);
        TextView btnAddEvent = root.findViewById(R.id.btn_home_cal_add_event);

        btnPrevMonth.setOnClickListener(v -> {
            displayedMonth1Based--;
            if (displayedMonth1Based < 1) {
                displayedMonth1Based = 12;
                displayedYear--;
            }
            renderEmbeddedCalendar();
        });

        btnNextMonth.setOnClickListener(v -> {
            displayedMonth1Based++;
            if (displayedMonth1Based > 12) {
                displayedMonth1Based = 1;
                displayedYear++;
            }
            renderEmbeddedCalendar();
        });

        btnCalToday.setOnClickListener(v -> {
            resetCalendarToToday();
            renderEmbeddedCalendar();
        });

        btnAddEvent.setOnClickListener(v ->
                EventFormDialog.show(activity, null, selectedIsoDate, activity::refreshAllSections));

        // Quick Access actions
        root.findViewById(R.id.btn_quick_task).setOnClickListener(v -> activity.onQuickCreateTask());
        root.findViewById(R.id.btn_quick_note).setOnClickListener(v -> activity.onQuickCreateNote());
        root.findViewById(R.id.btn_quick_class).setOnClickListener(v -> activity.onQuickCreateClass());
    }

    private void resetCalendarToToday() {
        selectedIsoDate = DateTimeUtils.todayIso();
        calendarUsesJalali = LocaleHelper.isPersian(activity);
        int[] gYmd = DateTimeUtils.parseIsoDate(selectedIsoDate);
        if (calendarUsesJalali) {
            JalaliCalendar.YearMonthDay j = JalaliCalendar.gregorianToJalali(gYmd[0], gYmd[1], gYmd[2]);
            displayedYear = j.year;
            displayedMonth1Based = j.month;
        } else {
            displayedYear = gYmd[0];
            displayedMonth1Based = gYmd[1];
        }
    }

    public void refresh() {
        boolean isFa = LocaleHelper.isPersian(activity);
        if (isFa != calendarUsesJalali) {
            resetCalendarToToday();
        }

        UserPreferences prefs = new UserPreferences(activity);
        LivaRepository repo = LivaRepository.getInstance(activity);
        UserProfile profile = prefs.getUserProfile();

        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        String baseGreeting = activity.getString(DateTimeUtils.getGreetingStringRes(hour));
        if (!profile.fullName.trim().isEmpty()) {
            tvGreeting.setText(activity.getString(
                    R.string.greeting_with_name, baseGreeting, profile.fullName.trim()));
        } else {
            tvGreeting.setText(baseGreeting);
        }

        String todayIso = DateTimeUtils.todayIso();
        tvDatePrimary.setText(DateTimeUtils.formatFullDate(activity, todayIso));
        tvDateSecondary.setText(DateTimeUtils.formatSecondaryCalendarHint(activity, todayIso));

        int[] counts = repo.getTaskCounts(); // [total, completed, pending]
        int totalTasks = counts[0];
        int completedTasks = counts[1];
        int pendingTasks = counts[2];

        float fraction = totalTasks == 0 ? 0f : ((float) completedTasks / (float) totalTasks);
        ringProgress.setProgressFraction(fraction, true);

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

        tvStatTasks.setText(LocaleHelper.formatNumber(activity, pendingTasks));
        tvStatExams.setText(LocaleHelper.formatNumber(activity, repo.getPendingAssignmentsAndExamsCount()));
        tvStatNotes.setText(LocaleHelper.formatNumber(activity, repo.getNotesCount()));
        tvStatClasses.setText(LocaleHelper.formatNumber(activity, repo.getWeeklyClassesCount()));

        renderEmbeddedCalendar();
        renderTodayTasks(repo.getTasksForDate(todayIso));
    }

    private void renderEmbeddedCalendar() {
        boolean isFa = LocaleHelper.isPersian(activity);
        UserPreferences prefs = new UserPreferences(activity);
        LivaRepository repo = LivaRepository.getInstance(activity);
        int firstDayOfWeek = prefs.getResolvedFirstDayOfWeek(isFa); // 1=Sun .. 7=Sat

        tvCalMonthTitle.setText(
                DateTimeUtils.formatMonthYearTitle(displayedYear, displayedMonth1Based, calendarUsesJalali)
        );

        // Weekday headers
        containerCalWeekdays.removeAllViews();
        for (int i = 0; i < 7; i++) {
            int calDay = ((firstDayOfWeek - 1 + i) % 7) + 1;
            TextView tv = new TextView(activity);
            tv.setLayoutParams(new LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1f
            ));
            tv.setGravity(Gravity.CENTER);
            tv.setText(weekdayShortLabel(calDay));
            tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
            tv.setTypeface(null, android.graphics.Typeface.BOLD);
            tv.setTextColor(activity.getColor(R.color.liva_text_muted));
            containerCalWeekdays.addView(tv);
        }

        int daysInMonth;
        String firstIso;
        String lastIso;
        int firstDow;

        if (calendarUsesJalali) {
            daysInMonth = JalaliCalendar.getDaysInJalaliMonth(displayedYear, displayedMonth1Based);
            JalaliCalendar.YearMonthDay gStart = JalaliCalendar.jalaliToGregorian(displayedYear, displayedMonth1Based, 1);
            JalaliCalendar.YearMonthDay gEnd = JalaliCalendar.jalaliToGregorian(displayedYear, displayedMonth1Based, daysInMonth);
            firstIso = DateTimeUtils.toIsoDate(gStart.year, gStart.month, gStart.day);
            lastIso = DateTimeUtils.toIsoDate(gEnd.year, gEnd.month, gEnd.day);
            firstDow = DateTimeUtils.getDayOfWeek(gStart.year, gStart.month, gStart.day);
        } else {
            daysInMonth = JalaliCalendar.getDaysInGregorianMonth(displayedYear, displayedMonth1Based);
            firstIso = DateTimeUtils.toIsoDate(displayedYear, displayedMonth1Based, 1);
            lastIso = DateTimeUtils.toIsoDate(displayedYear, displayedMonth1Based, daysInMonth);
            firstDow = DateTimeUtils.getDayOfWeek(displayedYear, displayedMonth1Based, 1);
        }

        Set<String> scheduledIsoDates = repo.getScheduledIsoDatesBetween(firstIso, lastIso);
        String todayIso = DateTimeUtils.todayIso();

        containerCalGrid.removeAllViews();
        int leadingBlanks = (firstDow - firstDayOfWeek + 7) % 7;
        int dayCounter = 1;

        for (int week = 0; week < 6; week++) {
            if (dayCounter > daysInMonth) {
                break;
            }
            LinearLayout row = new LinearLayout(activity);
            row.setLayoutParams(new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    UiStyleUtils.dp(activity, 42)
            ));
            row.setOrientation(LinearLayout.HORIZONTAL);

            for (int col = 0; col < 7; col++) {
                int cellIndex = week * 7 + col;
                LinearLayout cell = new LinearLayout(activity);
                cell.setLayoutParams(new LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        1f
                ));
                cell.setOrientation(LinearLayout.VERTICAL);
                cell.setGravity(Gravity.CENTER);

                if (cellIndex >= leadingBlanks && dayCounter <= daysInMonth) {
                    final int dayNum = dayCounter++;
                    final String cellIso;
                    if (calendarUsesJalali) {
                        JalaliCalendar.YearMonthDay g = JalaliCalendar.jalaliToGregorian(
                                displayedYear, displayedMonth1Based, dayNum);
                        cellIso = DateTimeUtils.toIsoDate(g.year, g.month, g.day);
                    } else {
                        cellIso = DateTimeUtils.toIsoDate(displayedYear, displayedMonth1Based, dayNum);
                    }

                    boolean isSelected = cellIso.equals(selectedIsoDate);
                    boolean isToday = cellIso.equals(todayIso);
                    boolean hasItems = scheduledIsoDates.contains(cellIso);

                    TextView numTv = new TextView(activity);
                    int numSize = UiStyleUtils.dp(activity, 28);
                    numTv.setLayoutParams(new LinearLayout.LayoutParams(numSize, numSize));
                    numTv.setGravity(Gravity.CENTER);
                    numTv.setText(LocaleHelper.localizeDigits(String.valueOf(dayNum), isFa));
                    numTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);

                    if (isSelected) {
                        numTv.setBackground(UiStyleUtils.makeCircle(
                                activity.getColor(R.color.liva_primary), 0, 0));
                        numTv.setTextColor(activity.getColor(R.color.liva_on_primary));
                        numTv.setTypeface(null, android.graphics.Typeface.BOLD);
                    } else if (isToday) {
                        numTv.setBackground(UiStyleUtils.makeCircle(
                                0x00000000,
                                UiStyleUtils.dp(activity, 1.5f),
                                activity.getColor(R.color.liva_primary)
                        ));
                        numTv.setTextColor(activity.getColor(R.color.liva_primary));
                        numTv.setTypeface(null, android.graphics.Typeface.BOLD);
                    } else {
                        numTv.setTextColor(activity.getColor(R.color.liva_text_primary));
                    }
                    cell.addView(numTv);

                    View dot = new View(activity);
                    int dotSz = UiStyleUtils.dp(activity, 4.5f);
                    LinearLayout.LayoutParams dotLp = new LinearLayout.LayoutParams(dotSz, dotSz);
                    dotLp.topMargin = UiStyleUtils.dp(activity, 2);
                    dot.setLayoutParams(dotLp);
                    if (hasItems) {
                        dot.setBackground(UiStyleUtils.makeCircle(
                                isSelected
                                        ? activity.getColor(R.color.liva_primary)
                                        : activity.getColor(R.color.liva_warning),
                                0,
                                0
                        ));
                    }
                    cell.addView(dot);

                    cell.setOnClickListener(v -> {
                        selectedIsoDate = cellIso;
                        renderEmbeddedCalendar();
                    });
                }
                row.addView(cell);
            }
            containerCalGrid.addView(row);
        }

        renderSelectedDayItems(repo, isFa);
    }

    private void renderSelectedDayItems(LivaRepository repo, boolean isFa) {
        String dateHeader = DateTimeUtils.formatFullDate(activity, selectedIsoDate);
        tvCalSelectedDay.setText(activity.getString(R.string.calendar_selected_day_fmt, dateHeader));

        containerCalDayEvents.removeAllViews();
        List<CalendarEvent> dayEvents = repo.getEventsForDate(selectedIsoDate);
        List<TaskItem> dayTasks = repo.getTasksForDate(selectedIsoDate);

        if (dayEvents.isEmpty() && dayTasks.isEmpty()) {
            TextView emptyTv = new TextView(activity);
            emptyTv.setText(R.string.calendar_no_items_day);
            emptyTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
            emptyTv.setTextColor(activity.getColor(R.color.liva_text_muted));
            emptyTv.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
            containerCalDayEvents.addView(emptyTv);
            return;
        }

        for (CalendarEvent ev : dayEvents) {
            int barColor = UiStyleUtils.getAvatarColor(ev.colorIndex);

            LinearLayout row = new LinearLayout(activity);
            LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            rLp.topMargin = UiStyleUtils.dp(activity, 6);
            row.setLayoutParams(rLp);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackgroundResource(R.drawable.bg_chip_unselected);
            int p = UiStyleUtils.dp(activity, 10);
            row.setPaddingRelative(p, UiStyleUtils.dp(activity, 8), UiStyleUtils.dp(activity, 8), UiStyleUtils.dp(activity, 8));
            row.setOnClickListener(v ->
                    EventFormDialog.show(activity, ev, ev.eventDate, activity::refreshAllSections));

            View bar = new View(activity);
            LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(
                    UiStyleUtils.dp(activity, 4),
                    UiStyleUtils.dp(activity, 28)
            );
            bLp.setMarginEnd(UiStyleUtils.dp(activity, 10));
            bar.setLayoutParams(bLp);
            bar.setBackground(UiStyleUtils.makeRoundedRect(activity, barColor, 4f, 0));
            row.addView(bar);

            LinearLayout infoCol = new LinearLayout(activity);
            infoCol.setLayoutParams(new LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1f
            ));
            infoCol.setOrientation(LinearLayout.VERTICAL);

            TextView titleTv = new TextView(activity);
            titleTv.setText(LocaleHelper.localizeDigits(ev.title, isFa));
            titleTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
            titleTv.setTypeface(null, android.graphics.Typeface.BOLD);
            titleTv.setTextColor(activity.getColor(R.color.liva_text_primary));
            titleTv.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
            infoCol.addView(titleTv);

            String timeRange = DateTimeUtils.formatTime(activity, ev.startTime)
                    + " – "
                    + DateTimeUtils.formatTime(activity, ev.endTime);
            if (!TextUtils.isEmpty(ev.location)) {
                timeRange += " · " + ev.location;
            }
            TextView subTv = new TextView(activity);
            subTv.setText(timeRange);
            subTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
            subTv.setTextColor(activity.getColor(R.color.liva_text_secondary));
            subTv.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
            infoCol.addView(subTv);

            row.addView(infoCol);

            ImageButton moreBtn = UiStyleUtils.buildMoreOptionsButton(
                    activity,
                    () -> EventFormDialog.show(activity, ev, ev.eventDate, activity::refreshAllSections),
                    () -> UiStyleUtils.confirmDeleteIfNeeded(activity, ev.title, () -> {
                        repo.deleteEvent(ev.id);
                        Toast.makeText(activity, R.string.event_deleted, Toast.LENGTH_SHORT).show();
                        activity.refreshAllSections();
                    })
            );
            row.addView(moreBtn);

            containerCalDayEvents.addView(row);
        }

        // Also show tasks due on the selected calendar day if it's a different day than today
        if (!selectedIsoDate.equals(DateTimeUtils.todayIso())) {
            for (TaskItem t : dayTasks) {
                containerCalDayEvents.addView(
                        TaskCardRenderer.buildTaskCard(activity, t, true, this)
                );
            }
        }
    }

    private void renderTodayTasks(List<TaskItem> todayTasks) {
        containerTodayTasks.removeAllViews();
        if (todayTasks.isEmpty()) {
            TextView tv = new TextView(activity);
            tv.setText(R.string.home_empty_today_tasks);
            tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
            tv.setTextColor(activity.getColor(R.color.liva_text_secondary));
            tv.setBackgroundResource(R.drawable.bg_card);
            int pad = UiStyleUtils.dp(activity, 16);
            tv.setPadding(pad, pad, pad, pad);
            tv.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
            containerTodayTasks.addView(tv);
            return;
        }

        int limit = Math.min(6, todayTasks.size());
        for (int i = 0; i < limit; i++) {
            TaskItem t = todayTasks.get(i);
            containerTodayTasks.addView(
                    TaskCardRenderer.buildTaskCard(activity, t, true, this)
            );
        }
    }

    @Override
    public void onToggleCompleted(TaskItem item) {
        LivaRepository.getInstance(activity).setTaskCompleted(item.id, !item.completed);
        activity.refreshAllSections();
    }

    @Override
    public void onEditTask(TaskItem item) {
        TaskFormDialog.show(activity, item, item.taskType, activity::refreshAllSections);
    }

    @Override
    public void onDeleteTask(TaskItem item) {
        UiStyleUtils.confirmDeleteIfNeeded(activity, item.title, () -> {
            LivaRepository.getInstance(activity).deleteTask(item.id);
            Toast.makeText(activity, R.string.task_deleted, Toast.LENGTH_SHORT).show();
            activity.refreshAllSections();
        });
    }

    private String weekdayShortLabel(int calDay) {
        switch (calDay) {
            case Calendar.SATURDAY:
                return activity.getString(R.string.weekday_short_sat);
            case Calendar.SUNDAY:
                return activity.getString(R.string.weekday_short_sun);
            case Calendar.MONDAY:
                return activity.getString(R.string.weekday_short_mon);
            case Calendar.TUESDAY:
                return activity.getString(R.string.weekday_short_tue);
            case Calendar.WEDNESDAY:
                return activity.getString(R.string.weekday_short_wed);
            case Calendar.THURSDAY:
                return activity.getString(R.string.weekday_short_thu);
            case Calendar.FRIDAY:
                return activity.getString(R.string.weekday_short_fri);
            default:
                return "";
        }
    }
}
