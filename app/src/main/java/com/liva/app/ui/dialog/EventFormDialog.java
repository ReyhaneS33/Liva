package com.liva.app.ui.dialog;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import com.liva.app.R;
import com.liva.app.data.LivaRepository;
import com.liva.app.data.UserPreferences;
import com.liva.app.model.CalendarEvent;
import com.liva.app.ui.BaseActivity;
import com.liva.app.util.DateTimeUtils;

/**
 * Modal dialog for creating or editing a CalendarEvent with reminder options.
 */
public final class EventFormDialog {

    private static final int[] REMINDER_MINUTE_OPTIONS = {-1, 0, 10, 30, 60};

    private EventFormDialog() {
    }

    public static void show(
            BaseActivity activity,
            CalendarEvent existingOrNull,
            String defaultIsoDate,
            Runnable onSaved) {

        View root = LayoutInflater.from(activity).inflate(R.layout.dialog_event_form, null);
        TextView tvTitle = root.findViewById(R.id.tv_event_dialog_title);
        EditText etTitle = root.findViewById(R.id.et_event_title);
        EditText etLocation = root.findViewById(R.id.et_event_location);
        TextView btnDate = root.findViewById(R.id.btn_event_pick_date);
        TextView btnStartTime = root.findViewById(R.id.btn_event_start_time);
        TextView btnEndTime = root.findViewById(R.id.btn_event_end_time);
        Spinner spReminder = root.findViewById(R.id.sp_event_reminder);
        EditText etDesc = root.findViewById(R.id.et_event_desc);
        TextView btnCancel = root.findViewById(R.id.btn_event_cancel);
        TextView btnSave = root.findViewById(R.id.btn_event_save);

        String[] reminderLabels = {
                activity.getString(R.string.reminder_none),
                activity.getString(R.string.reminder_at_time),
                activity.getString(R.string.reminder_10_min),
                activity.getString(R.string.reminder_30_min),
                activity.getString(R.string.reminder_60_min)
        };
        spReminder.setAdapter(new ArrayAdapter<>(
                activity, android.R.layout.simple_spinner_dropdown_item, reminderLabels));

        final CalendarEvent working = (existingOrNull != null) ? existingOrNull : new CalendarEvent();
        if (existingOrNull != null) {
            tvTitle.setText(R.string.calendar_edit_event);
            etTitle.setText(working.title);
            etLocation.setText(working.location);
            etDesc.setText(working.description);
        } else {
            tvTitle.setText(R.string.calendar_add_event);
            working.eventDate = (defaultIsoDate != null && !defaultIsoDate.isEmpty())
                    ? defaultIsoDate
                    : DateTimeUtils.todayIso();
            working.startTime = "10:00";
            working.endTime = "11:00";
            working.reminderMinutes = 10;
        }

        int remIdx = 2;
        for (int i = 0; i < REMINDER_MINUTE_OPTIONS.length; i++) {
            if (REMINDER_MINUTE_OPTIONS[i] == working.reminderMinutes) {
                remIdx = i;
                break;
            }
        }
        spReminder.setSelection(remIdx);

        final String[] selectedDate = {working.eventDate};
        final String[] startHm = {working.startTime == null ? "10:00" : working.startTime};
        final String[] endHm = {working.endTime == null ? "11:00" : working.endTime};

        btnDate.setText(DateTimeUtils.formatFullDate(activity, selectedDate[0]));
        btnStartTime.setText(DateTimeUtils.formatTime(activity, startHm[0]));
        btnEndTime.setText(DateTimeUtils.formatTime(activity, endHm[0]));

        boolean is24h = new UserPreferences(activity).isUse24HourFormat();

        btnDate.setOnClickListener(v -> {
            int[] ymd = DateTimeUtils.parseIsoDate(selectedDate[0]);
            new DatePickerDialog(activity, (view, y, m, d) -> {
                selectedDate[0] = DateTimeUtils.toIsoDate(y, m + 1, d);
                btnDate.setText(DateTimeUtils.formatFullDate(activity, selectedDate[0]));
            }, ymd[0], ymd[1] - 1, ymd[2]).show();
        });

        btnStartTime.setOnClickListener(v -> {
            int[] hm = DateTimeUtils.parseTime(startHm[0]);
            new TimePickerDialog(activity, (view, h, min) -> {
                startHm[0] = DateTimeUtils.toTime24(h, min);
                btnStartTime.setText(DateTimeUtils.formatTime(activity, startHm[0]));
            }, hm[0], hm[1], is24h).show();
        });

        btnEndTime.setOnClickListener(v -> {
            int[] hm = DateTimeUtils.parseTime(endHm[0]);
            new TimePickerDialog(activity, (view, h, min) -> {
                endHm[0] = DateTimeUtils.toTime24(h, min);
                btnEndTime.setText(DateTimeUtils.formatTime(activity, endHm[0]));
            }, hm[0], hm[1], is24h).show();
        });

        AlertDialog dialog = new AlertDialog.Builder(activity, R.style.Theme_Liva_Dialog)
                .setView(root)
                .create();

        btnCancel.setOnClickListener(v -> dialog.dismiss());
        btnSave.setOnClickListener(v -> {
            String rawTitle = etTitle.getText().toString().trim();
            if (rawTitle.isEmpty()) {
                Toast.makeText(activity, R.string.event_title_required, Toast.LENGTH_SHORT).show();
                return;
            }
            int chosenReminder = REMINDER_MINUTE_OPTIONS[spReminder.getSelectedItemPosition()];
            if (chosenReminder >= 0) {
                activity.requestNotificationPermissionIfNeeded();
            }

            working.title = rawTitle;
            working.location = etLocation.getText().toString().trim();
            working.description = etDesc.getText().toString().trim();
            working.eventDate = selectedDate[0];
            working.startTime = startHm[0];
            working.endTime = endHm[0];
            working.reminderMinutes = chosenReminder;

            LivaRepository.getInstance(activity).saveEvent(working);
            Toast.makeText(activity, R.string.event_saved, Toast.LENGTH_SHORT).show();
            dialog.dismiss();
            if (onSaved != null) {
                onSaved.run();
            }
        });

        dialog.show();
    }
}
