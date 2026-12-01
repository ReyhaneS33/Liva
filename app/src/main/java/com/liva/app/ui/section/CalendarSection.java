package com.liva.app.ui.section;

import android.graphics.Paint;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.liva.app.R;
import com.liva.app.data.LivaRepository;
import com.liva.app.data.UserPreferences;
import com.liva.app.model.CalendarEvent;
import com.liva.app.model.TaskItem;
import com.liva.app.ui.MainActivity;
import com.liva.app.ui.dialog.EventFormDialog;
import com.liva.app.ui.dialog.TaskFormDialog;
import com.liva.app.util.DateTimeUtils;
import com.liva.app.util.JalaliCalendar;
import com.liva.app.util.LocaleHelper;
import com.liva.app.util.UiStyleUtils;

import java.util.List;
import java.util.Set;

/**
 * Controller for Feature 4: Calendar and Reminders.
 * Supports authentic Jalali (Solar Hijri) monthly calendar in Persian and Gregorian in English.
 */
public class CalendarSection {

    private static final String[] EN_SHORT_DAYS = {"", "Su", "Mo", "Tu", "We", "Th", "Fr", "Sa"};
    private static final String[] FA_SHORT_DAYS = {"", "ی", "د", "س", "چ", "پ", "ج", "ش"};

    private final MainActivity activity;
    private final TextView tvMonthTitle;
    private final LinearLayout weekdaysContainer;
    private final LinearLayout gridContainer;
    private final TextView tvSelectedDayHeader;
    private final LinearLayout dayItemsContainer;

    private String selectedIsoDate;
    private int displayedYear;
    private int displayedMonth; // 1..12 in active calendar system

    public CalendarSection(MainActivity activity, View root) {
        this.activity = activity;
        this.tvMonthTitle = root.findViewById(R.id.tv_cal_month_title);
        this.weekdaysContainer = root.findViewById(R.id.container_cal_weekdays);
        this.gridContainer = root.findViewById(R.id.container_cal_grid);
        this.tvSelectedDayHeader = root.findViewById(R.id.tv_cal_selected_day);
        this.dayItemsContainer = root.findViewById(R.id.container_cal_day_items);

        this.selectedIsoDate = DateTimeUtils.todayIso();
        syncDisplayedMonthToSelectedDate();

        root.findViewById(R.id.btn_cal_prev_month).setOnClickListener(v -> shiftMonth(-1));
        root.findViewById(R.id.btn_cal_next_month).setOnClickListener(v -> shiftMonth(1));
        root.findViewById(R.id.btn_cal_today).setOnClickListener(v -> {
            selectedIsoDate = DateTimeUtils.todayIso();
            syncDisplayedMonthToSelectedDate();
            refresh();
        });
        root.findViewById(R.id.btn_cal_inline_add_event).setOnClickListener(v -> openNewEventDialog());
    }

    public String getSelectedIsoDate() {
        return selectedIsoDate;
    }

    public void openNewEventDialog() {
        EventFormDialog.show(activity, null, selectedIsoDate, activity::refreshAllSections);
    }

    private void syncDisplayedMonthToSelectedDate() {
        int[] gYmd = DateTimeUtils.parseIsoDate(selectedIsoDate);
        if (LocaleHelper.isPersian(activity)) {
            JalaliCalendar.YearMonthDay j = JalaliCalendar.gregorianToJalali(gYmd[0], gYmd[1], gYmd[2]);
            displayedYear = j.year;
            displayedMonth = j.month;
        } else {
            displayedYear = gYmd[0];
            displayedMonth = gYmd[1];
        }
    }

    private void shiftMonth(int delta) {
        displayedMonth += delta;
        if (displayedMonth < 1) {
            displayedMonth = 12;
            displayedYear--;
        } else if (displayedMonth > 12) {
            displayedMonth = 1;
            displayedYear++;
        }
        refresh();
    }

    public void refresh() {
        boolean persian = LocaleHelper.isPersian(activity);
        int firstDow = new UserPreferences(activity).getResolvedFirstDayOfWeek(persian);

        tvMonthTitle.setText(DateTimeUtils.formatMonthYearTitle(displayedYear, displayedMonth, persian));
        renderWeekdayHeader(persian, firstDow);
        renderMonthGrid(persian, firstDow);
        renderSelectedDayItems();
    }

    private void renderWeekdayHeader(boolean persian, int firstDow) {
        weekdaysContainer.removeAllViews();
        String[] names = persian ? FA_SHORT_DAYS : EN_SHORT_DAYS;
        for (int col = 0; col < 7; col++) {
            int dow = ((firstDow - 1 + col) % 7) + 1;
            TextView tv = new TextView(activity);
            tv.setLayoutParams(new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            tv.setGravity(Gravity.CENTER);
            tv.setText(names[dow]);
            tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
            tv.setTypeface(null, android.graphics.Typeface.BOLD);
            tv.setTextColor(activity.getColor(R.color.liva_text_secondary));
            weekdaysContainer.addView(tv);
        }
    }

    private void renderMonthGrid(boolean persian, int firstDow) {
        gridContainer.removeAllViews();

        int daysInMonth;
        String firstDayIso;
        String lastDayIso;

        if (persian) {
            daysInMonth = JalaliCalendar.getDaysInJalaliMonth(displayedYear, displayedMonth);
            JalaliCalendar.YearMonthDay gStart = JalaliCalendar.jalaliToGregorian(displayedYear, displayedMonth, 1);
            JalaliCalendar.YearMonthDay gEnd = JalaliCalendar.jalaliToGregorian(displayedYear, displayedMonth, daysInMonth);
            firstDayIso = DateTimeUtils.toIsoDate(gStart.year, gStart.month, gStart.day);
            lastDayIso = DateTimeUtils.toIsoDate(gEnd.year, gEnd.month, gEnd.day);
        } else {
            daysInMonth = JalaliCalendar.getDaysInGregorianMonth(displayedYear, displayedMonth);
            firstDayIso = DateTimeUtils.toIsoDate(displayedYear, displayedMonth, 1);
            lastDayIso = DateTimeUtils.toIsoDate(displayedYear, displayedMonth, daysInMonth);
        }

        int[] firstG = DateTimeUtils.parseIsoDate(firstDayIso);
        int startDow = DateTimeUtils.getDayOfWeek(firstG[0], firstG[1], firstG[2]); // 1..7
        int leadingBlanks = (startDow - firstDow + 7) % 7;

        Set<String> scheduledDates = LivaRepository.getInstance(activity)
                .getScheduledIsoDatesBetween(firstDayIso, lastDayIso);
        String todayIso = DateTimeUtils.todayIso();

        int totalCells = leadingBlanks + daysInMonth;
        int rows = (totalCells + 6) / 7;

        int dayCounter = 1;
        for (int r = 0; r < rows; r++) {
            LinearLayout rowLayout = new LinearLayout(activity);
            rowLayout.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            rowLp.topMargin = UiStyleUtils.dp(activity, 4);
            rowLayout.setLayoutParams(rowLp);

            for (int c = 0; c < 7; c++) {
                int cellIndex = r * 7 + c;
                LinearLayout cell = new LinearLayout(activity);
                cell.setOrientation(LinearLayout.VERTICAL);
                cell.setGravity(Gravity.CENTER);
                cell.setLayoutParams(new LinearLayout.LayoutParams(
                        0, UiStyleUtils.dp(activity, 44), 1f));

                if (cellIndex >= leadingBlanks && dayCounter <= daysInMonth) {
                    final int currentDay = dayCounter++;
                    final String cellIso;
                    if (persian) {
                        JalaliCalendar.YearMonthDay g = JalaliCalendar.jalaliToGregorian(
                                displayedYear, displayedMonth, currentDay);
                        cellIso = DateTimeUtils.toIsoDate(g.year, g.month, g.day);
                    } else {
                        cellIso = DateTimeUtils.toIsoDate(displayedYear, displayedMonth, currentDay);
                    }

                    boolean isSelected = cellIso.equals(selectedIsoDate);
                    boolean isToday = cellIso.equals(todayIso);
                    boolean hasItems = scheduledDates.contains(cellIso);

                    TextView tvNum = new TextView(activity);
                    int numSize = UiStyleUtils.dp(activity, 30);
                    tvNum.setLayoutParams(new LinearLayout.LayoutParams(numSize, numSize));
                    tvNum.setGravity(Gravity.CENTER);
                    tvNum.setText(LocaleHelper.localizeDigits(String.valueOf(currentDay), persian));
                    tvNum.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);

                    if (isSelected) {
                        tvNum.setBackground(UiStyleUtils.makeCircle(
                                activity.getColor(R.color.liva_primary), 0, 0));
                        tvNum.setTextColor(activity.getColor(R.color.liva_on_primary));
                        tvNum.setTypeface(null, android.graphics.Typeface.BOLD);
                    } else if (isToday) {
                        tvNum.setBackground(UiStyleUtils.makeCircle(
                                activity.getColor(R.color.liva_primary_container),
                                UiStyleUtils.dp(activity, 1),
                                activity.getColor(R.color.liva_primary)));
                        tvNum.setTextColor(activity.getColor(R.color.liva_on_primary_container));
                        tvNum.setTypeface(null, android.graphics.Typeface.BOLD);
                    } else {
                        tvNum.setTextColor(activity.getColor(R.color.liva_text_primary));
                    }
                    cell.addView(tvNum);

                    View dot = new View(activity);
                    int dotSize = UiStyleUtils.dp(activity, 5);
                    LinearLayout.LayoutParams dotLp = new LinearLayout.LayoutParams(dotSize, dotSize);
                    dotLp.topMargin = UiStyleUtils.dp(activity, 2);
                    dot.setLayoutParams(dotLp);
                    if (hasItems) {
                        dot.setBackground(UiStyleUtils.makeCircle(
                                activity.getColor(isSelected ? R.color.liva_secondary : R.color.liva_primary),
                                0, 0));
                    }
                    cell.addView(dot);

                    cell.setOnClickListener(v -> {
                        selectedIsoDate = cellIso;
                        refresh();
                    });
                }

                rowLayout.addView(cell);
            }
            gridContainer.addView(rowLayout);
        }
    }

    private void renderSelectedDayItems() {
        tvSelectedDayHeader.setText(activity.getString(
                R.string.calendar_selected_day_fmt,
                DateTimeUtils.formatFullDate(activity, selectedIsoDate)
        ));

        dayItemsContainer.removeAllViews();
        LivaRepository repo = LivaRepository.getInstance(activity);
        List<CalendarEvent> events = repo.getEventsForDate(selectedIsoDate);
        List<TaskItem> tasks = repo.getTasksForDate(selectedIsoDate);

        if (events.isEmpty() && tasks.isEmpty()) {
            TextView empty = new TextView(activity);
            empty.setBackgroundResource(R.drawable.bg_card);
            int p = UiStyleUtils.dp(activity, 20);
            empty.setPaddingRelative(p, p, p, p);
            empty.setGravity(Gravity.CENTER);
            empty.setText(R.string.calendar_no_items_day);
            empty.setTextColor(activity.getColor(R.color.liva_text_secondary));
            empty.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
            dayItemsContainer.addView(empty);
            return;
        }

        if (!events.isEmpty()) {
            dayItemsContainer.addView(buildSubsectionLabel(activity.getString(R.string.calendar_section_events)));
            for (CalendarEvent ev : events) {
                dayItemsContainer.addView(buildEventCard(ev));
            }
        }

        if (!tasks.isEmpty()) {
            dayItemsContainer.addView(buildSubsectionLabel(activity.getString(R.string.calendar_section_tasks)));
            for (TaskItem task : tasks) {
                dayItemsContainer.addView(buildDayTaskRow(task));
            }
        }
    }

    private View buildSubsectionLabel(String text) {
        TextView tv = new TextView(activity);
        tv.setText(text);
        tv.setTextColor(activity.getColor(R.color.liva_text_secondary));
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        tv.setTypeface(null, android.graphics.Typeface.BOLD);
        tv.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = UiStyleUtils.dp(activity, 6);
        lp.bottomMargin = UiStyleUtils.dp(activity, 6);
        tv.setLayoutParams(lp);
        return tv;
    }

    private View buildEventCard(CalendarEvent ev) {
        LinearLayout card = new LinearLayout(activity);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setBackgroundResource(R.drawable.bg_card_clickable);
        int pad = UiStyleUtils.dp(activity, 14);
        card.setPaddingRelative(pad, pad, pad, pad);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = UiStyleUtils.dp(activity, 8);
        card.setLayoutParams(lp);

        View bar = new View(activity);
        LinearLayout.LayoutParams barLp = new LinearLayout.LayoutParams(
                UiStyleUtils.dp(activity, 4), UiStyleUtils.dp(activity, 42));
        barLp.setMarginEnd(UiStyleUtils.dp(activity, 12));
        bar.setLayoutParams(barLp);
        bar.setBackground(UiStyleUtils.makeRoundedRect(
                activity, activity.getColor(R.color.liva_primary), 3f, 0));
        card.addView(bar);

        LinearLayout col = new LinearLayout(activity);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setLayoutParams(new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView tvTitle = new TextView(activity);
        tvTitle.setText(ev.title);
        tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
        tvTitle.setTypeface(null, android.graphics.Typeface.BOLD);
        tvTitle.setTextColor(activity.getColor(R.color.liva_text_primary));
        tvTitle.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
        col.addView(tvTitle);

        String timeText = DateTimeUtils.formatTime(activity, ev.startTime)
                + " - " + DateTimeUtils.formatTime(activity, ev.endTime);
        if (ev.location != null && !ev.location.isEmpty()) {
            timeText += " • " + ev.location;
        }
        if (ev.reminderMinutes >= 0) {
            timeText += " 🔔";
        }
        TextView tvMeta = new TextView(activity);
        tvMeta.setText(timeText);
        tvMeta.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        tvMeta.setTextColor(activity.getColor(R.color.liva_text_secondary));
        tvMeta.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
        col.addView(tvMeta);

        if (ev.description != null && !ev.description.isEmpty()) {
            TextView tvDesc = new TextView(activity);
            tvDesc.setText(ev.description);
            tvDesc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
            tvDesc.setTextColor(activity.getColor(R.color.liva_text_muted));
            tvDesc.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
            col.addView(tvDesc);
        }

        card.addView(col);

        ImageButton btnDel = new ImageButton(activity);
        int delSize = UiStyleUtils.dp(activity, 32);
        btnDel.setLayoutParams(new LinearLayout.LayoutParams(delSize, delSize));
        btnDel.setBackgroundResource(R.drawable.bg_icon_circle);
        btnDel.setImageResource(R.drawable.ic_delete);
        int ip = UiStyleUtils.dp(activity, 6);
        btnDel.setPadding(ip, ip, ip, ip);
        btnDel.setOnClickListener(v -> UiStyleUtils.confirmDeleteIfNeeded(activity, ev.title, () -> {
            LivaRepository.getInstance(activity).deleteEvent(ev.id);
            Toast.makeText(activity, R.string.event_deleted, Toast.LENGTH_SHORT).show();
            activity.refreshAllSections();
        }));
        card.addView(btnDel);

        card.setOnClickListener(v ->
                EventFormDialog.show(activity, ev, ev.eventDate, activity::refreshAllSections));
        return card;
    }

    private View buildDayTaskRow(TaskItem task) {
        LinearLayout card = new LinearLayout(activity);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setBackgroundResource(R.drawable.bg_card_clickable);
        int pad = UiStyleUtils.dp(activity, 13);
        card.setPaddingRelative(pad, pad, pad, pad);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = UiStyleUtils.dp(activity, 8);
        card.setLayoutParams(lp);

        ImageView ivCheck = new ImageView(activity);
        int sz = UiStyleUtils.dp(activity, 22);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(sz, sz);
        clp.setMarginEnd(UiStyleUtils.dp(activity, 10));
        ivCheck.setLayoutParams(clp);
        ivCheck.setImageResource(task.completed ? R.drawable.ic_check_circle : R.drawable.ic_circle_outline);
        ivCheck.setOnClickListener(v -> {
            LivaRepository.getInstance(activity).setTaskCompleted(task.id, !task.completed);
            activity.refreshAllSections();
        });
        card.addView(ivCheck);

        TextView tvTitle = new TextView(activity);
        tvTitle.setText(task.title);
        tvTitle.setLayoutParams(new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        tvTitle.setTextColor(activity.getColor(
                task.completed ? R.color.liva_text_muted : R.color.liva_text_primary));
        tvTitle.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
        if (task.completed) {
            tvTitle.setPaintFlags(tvTitle.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
        }
        card.addView(tvTitle);

        if (task.dueTime != null && !task.dueTime.isEmpty()) {
            TextView tvTime = new TextView(activity);
            tvTime.setText(DateTimeUtils.formatTime(activity, task.dueTime));
            tvTime.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
            tvTime.setTextColor(activity.getColor(R.color.liva_text_secondary));
            card.addView(tvTime);
        }

        card.setOnClickListener(v ->
                TaskFormDialog.show(activity, task, task.dueDate, activity::refreshAllSections));
        return card;
    }
}
