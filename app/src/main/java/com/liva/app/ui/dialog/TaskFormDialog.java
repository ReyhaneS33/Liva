package com.liva.app.ui.dialog;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import com.liva.app.R;
import com.liva.app.data.LivaRepository;
import com.liva.app.data.UserPreferences;
import com.liva.app.model.TaskItem;
import com.liva.app.ui.BaseActivity;
import com.liva.app.util.DateTimeUtils;

/**
 * Modal dialog for adding or editing a TaskItem with date, time, category, priority, and reminder.
 */
public final class TaskFormDialog {

    private static final String[] CATEGORY_KEYS = {
            "personal", "work", "study", "health", "shopping", "finance"
    };

    private static final int[] PRIORITY_VALUES = {3, 2, 1};

    private TaskFormDialog() {
    }

    public static void show(
            BaseActivity activity,
            TaskItem existingOrNull,
            String defaultIsoDate,
            Runnable onSaved) {

        View root = LayoutInflater.from(activity).inflate(R.layout.dialog_task_form, null);
        TextView tvTitle = root.findViewById(R.id.tv_task_dialog_title);
        EditText etTitle = root.findViewById(R.id.et_task_title);
        EditText etDesc = root.findViewById(R.id.et_task_desc);
        Spinner spCategory = root.findViewById(R.id.sp_task_category);
        Spinner spPriority = root.findViewById(R.id.sp_task_priority);
        TextView btnDate = root.findViewById(R.id.btn_task_pick_date);
        TextView btnTime = root.findViewById(R.id.btn_task_pick_time);
        Switch swReminder = root.findViewById(R.id.sw_task_reminder);
        TextView btnCancel = root.findViewById(R.id.btn_task_cancel);
        TextView btnSave = root.findViewById(R.id.btn_task_save);

        String[] categoryLabels = {
                activity.getString(R.string.cat_personal),
                activity.getString(R.string.cat_work),
                activity.getString(R.string.cat_study),
                activity.getString(R.string.cat_health),
                activity.getString(R.string.cat_shopping),
                activity.getString(R.string.cat_finance)
        };
        ArrayAdapter<String> catAdapter = new ArrayAdapter<>(
                activity, android.R.layout.simple_spinner_dropdown_item, categoryLabels);
        spCategory.setAdapter(catAdapter);

        String[] priorityLabels = {
                activity.getString(R.string.priority_high),
                activity.getString(R.string.priority_medium),
                activity.getString(R.string.priority_low)
        };
        ArrayAdapter<String> prioAdapter = new ArrayAdapter<>(
                activity, android.R.layout.simple_spinner_dropdown_item, priorityLabels);
        spPriority.setAdapter(prioAdapter);

        final TaskItem working = (existingOrNull != null) ? existingOrNull : new TaskItem();
        if (existingOrNull != null) {
            tvTitle.setText(R.string.task_edit_title);
            etTitle.setText(working.title);
            etDesc.setText(working.description);
        } else {
            tvTitle.setText(R.string.task_add_title);
            working.dueDate = (defaultIsoDate != null && !defaultIsoDate.isEmpty())
                    ? defaultIsoDate
                    : DateTimeUtils.todayIso();
            working.dueTime = "09:00";
            working.priority = 2;
        }

        int catIdx = 0;
        for (int i = 0; i < CATEGORY_KEYS.length; i++) {
            if (CATEGORY_KEYS[i].equals(working.category)) {
                catIdx = i;
                break;
            }
        }
        spCategory.setSelection(catIdx);

        int prioIdx = 1;
        for (int i = 0; i < PRIORITY_VALUES.length; i++) {
            if (PRIORITY_VALUES[i] == working.priority) {
                prioIdx = i;
                break;
            }
        }
        spPriority.setSelection(prioIdx);

        final String[] selectedDate = {
                (working.dueDate == null || working.dueDate.isEmpty())
                        ? DateTimeUtils.todayIso()
                        : working.dueDate
        };
        final String[] selectedTime = {
                working.dueTime == null ? "" : working.dueTime
        };

        btnDate.setText(DateTimeUtils.formatShortDate(activity, selectedDate[0]));
        btnTime.setText(selectedTime[0].isEmpty()
                ? activity.getString(R.string.task_select_time)
                : DateTimeUtils.formatTime(activity, selectedTime[0]));
        swReminder.setChecked(working.hasReminder);

        btnDate.setOnClickListener(v -> {
            int[] ymd = DateTimeUtils.parseIsoDate(selectedDate[0]);
            new DatePickerDialog(activity, (view, y, m, d) -> {
                selectedDate[0] = DateTimeUtils.toIsoDate(y, m + 1, d);
                btnDate.setText(DateTimeUtils.formatShortDate(activity, selectedDate[0]));
            }, ymd[0], ymd[1] - 1, ymd[2]).show();
        });

        boolean is24h = new UserPreferences(activity).isUse24HourFormat();
        btnTime.setOnClickListener(v -> {
            int[] hm = DateTimeUtils.parseTime(selectedTime[0]);
            new TimePickerDialog(activity, (view, h, min) -> {
                selectedTime[0] = DateTimeUtils.toTime24(h, min);
                btnTime.setText(DateTimeUtils.formatTime(activity, selectedTime[0]));
            }, hm[0], hm[1], is24h).show();
        });

        swReminder.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked) {
                activity.requestNotificationPermissionIfNeeded();
                if (selectedTime[0].isEmpty()) {
                    selectedTime[0] = "09:00";
                    btnTime.setText(DateTimeUtils.formatTime(activity, selectedTime[0]));
                }
            }
        });

        AlertDialog dialog = new AlertDialog.Builder(activity, R.style.Theme_Liva_Dialog)
                .setView(root)
                .create();

        btnCancel.setOnClickListener(v -> dialog.dismiss());
        btnSave.setOnClickListener(v -> {
            String rawTitle = etTitle.getText().toString().trim();
            if (rawTitle.isEmpty()) {
                Toast.makeText(activity, R.string.task_title_required, Toast.LENGTH_SHORT).show();
                return;
            }
            working.title = rawTitle;
            working.description = etDesc.getText().toString().trim();
            working.category = CATEGORY_KEYS[spCategory.getSelectedItemPosition()];
            working.priority = PRIORITY_VALUES[spPriority.getSelectedItemPosition()];
            working.dueDate = selectedDate[0];
            working.dueTime = selectedTime[0];
            working.hasReminder = swReminder.isChecked();

            LivaRepository.getInstance(activity).saveTask(working);
            Toast.makeText(activity, R.string.task_saved, Toast.LENGTH_SHORT).show();
            dialog.dismiss();
            if (onSaved != null) {
                onSaved.run();
            }
        });

        dialog.show();
    }
}
