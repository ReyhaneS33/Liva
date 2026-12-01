package com.liva.app.ui.dialog;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.text.TextUtils;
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
import com.liva.app.ui.section.TaskCardRenderer;
import com.liva.app.util.DateTimeUtils;
import com.liva.app.util.UiStyleUtils;

/**
 * Modal dialog for creating or editing a TaskItem with a 3-way Task Type selector:
 * Daily Task ("کار روزمره"), Assignment ("تکلیف"), or Exam ("امتحان").
 */
public final class TaskFormDialog {

    private static final String[] CATEGORY_KEYS = {
            "personal", "work", "study", "health", "shopping", "finance"
    };

    private static final int[] PRIORITY_VALUES = {1, 2, 3}; // Low, Medium, High

    private TaskFormDialog() {
    }

    public static void show(
            BaseActivity activity,
            TaskItem existingOrNull,
            String presetType,
            Runnable onSaved) {

        boolean isEdit = existingOrNull != null;
        UserPreferences prefs = new UserPreferences(activity);

        View view = LayoutInflater.from(activity).inflate(R.layout.dialog_task_form, null);
        TextView tvTitle = view.findViewById(R.id.tv_task_dialog_title);
        TextView btnTypeDaily = view.findViewById(R.id.btn_type_daily);
        TextView btnTypeAssignment = view.findViewById(R.id.btn_type_assignment);
        TextView btnTypeExam = view.findViewById(R.id.btn_type_exam);

        EditText etTitle = view.findViewById(R.id.et_task_title);
        EditText etDesc = view.findViewById(R.id.et_task_desc);
        Spinner spCategory = view.findViewById(R.id.sp_task_category);
        Spinner spPriority = view.findViewById(R.id.sp_task_priority);
        TextView btnDate = view.findViewById(R.id.btn_task_pick_date);
        TextView btnTime = view.findViewById(R.id.btn_task_pick_time);
        Switch swReminder = view.findViewById(R.id.sw_task_reminder);
        TextView btnCancel = view.findViewById(R.id.btn_task_cancel);
        TextView btnSave = view.findViewById(R.id.btn_task_save);

        tvTitle.setText(isEdit ? R.string.task_edit_title : R.string.task_add_title);

        String[] categoryLabels = {
                activity.getString(R.string.cat_personal),
                activity.getString(R.string.cat_work),
                activity.getString(R.string.cat_study),
                activity.getString(R.string.cat_health),
                activity.getString(R.string.cat_shopping),
                activity.getString(R.string.cat_finance)
        };
        spCategory.setAdapter(new ArrayAdapter<>(
                activity, android.R.layout.simple_spinner_dropdown_item, categoryLabels));

        String[] priorityLabels = {
                activity.getString(R.string.priority_low),
                activity.getString(R.string.priority_medium),
                activity.getString(R.string.priority_high)
        };
        spPriority.setAdapter(new ArrayAdapter<>(
                activity, android.R.layout.simple_spinner_dropdown_item, priorityLabels));

        final TaskItem working = isEdit ? existingOrNull : new TaskItem();
        final String[] selectedType = {
                isEdit
                        ? normalizeType(working.taskType)
                        : normalizeType(presetType)
        };
        final String[] selectedDate = {
                (isEdit && !TextUtils.isEmpty(working.dueDate))
                        ? working.dueDate
                        : DateTimeUtils.todayIso()
        };
        final String[] selectedTime = {
                (isEdit && !TextUtils.isEmpty(working.dueTime))
                        ? working.dueTime
                        : "09:00"
        };

        Runnable refreshTypeButtons = () -> {
            styleTypeOption(activity, btnTypeDaily, TaskItem.TYPE_DAILY,
                    TaskItem.TYPE_DAILY.equals(selectedType[0]));
            styleTypeOption(activity, btnTypeAssignment, TaskItem.TYPE_ASSIGNMENT,
                    TaskItem.TYPE_ASSIGNMENT.equals(selectedType[0]));
            styleTypeOption(activity, btnTypeExam, TaskItem.TYPE_EXAM,
                    TaskItem.TYPE_EXAM.equals(selectedType[0]));
        };
        refreshTypeButtons.run();

        btnTypeDaily.setOnClickListener(v -> {
            selectedType[0] = TaskItem.TYPE_DAILY;
            refreshTypeButtons.run();
        });
        btnTypeAssignment.setOnClickListener(v -> {
            selectedType[0] = TaskItem.TYPE_ASSIGNMENT;
            if (!isEdit) {
                spCategory.setSelection(2); // Study
            }
            refreshTypeButtons.run();
        });
        btnTypeExam.setOnClickListener(v -> {
            selectedType[0] = TaskItem.TYPE_EXAM;
            if (!isEdit) {
                spCategory.setSelection(2); // Study
                spPriority.setSelection(2); // High
            }
            refreshTypeButtons.run();
        });

        if (isEdit) {
            etTitle.setText(working.title);
            etDesc.setText(working.description);
            spCategory.setSelection(findCategoryIndex(working.category));
            int pIdx = working.priority >= 3 ? 2 : (working.priority <= 1 ? 0 : 1);
            spPriority.setSelection(pIdx);
            swReminder.setChecked(working.hasReminder);
        } else {
            if (TaskItem.TYPE_ASSIGNMENT.equals(selectedType[0])
                    || TaskItem.TYPE_EXAM.equals(selectedType[0])) {
                spCategory.setSelection(2);
            } else {
                spCategory.setSelection(0);
            }
            spPriority.setSelection(TaskItem.TYPE_EXAM.equals(selectedType[0]) ? 2 : 1);
            swReminder.setChecked(false);
        }

        btnDate.setText(DateTimeUtils.formatShortDate(activity, selectedDate[0]));
        btnTime.setText(DateTimeUtils.formatTime(activity, selectedTime[0]));

        btnDate.setOnClickListener(v -> {
            int[] ymd = DateTimeUtils.parseIsoDate(selectedDate[0]);
            new DatePickerDialog(activity, (picker, y, m, d) -> {
                selectedDate[0] = DateTimeUtils.toIsoDate(y, m + 1, d);
                btnDate.setText(DateTimeUtils.formatShortDate(activity, selectedDate[0]));
            }, ymd[0], ymd[1] - 1, ymd[2]).show();
        });

        btnTime.setOnClickListener(v -> {
            int[] hm = DateTimeUtils.parseTime(selectedTime[0]);
            new TimePickerDialog(activity, (picker, h, m) -> {
                selectedTime[0] = DateTimeUtils.toTime24(h, m);
                btnTime.setText(DateTimeUtils.formatTime(activity, selectedTime[0]));
            }, hm[0], hm[1], prefs.isUse24HourFormat()).show();
        });

        AlertDialog dialog = new AlertDialog.Builder(activity, R.style.Theme_Liva_Dialog)
                .setView(view)
                .create();

        btnCancel.setOnClickListener(v -> dialog.dismiss());

        btnSave.setOnClickListener(v -> {
            String title = etTitle.getText().toString().trim();
            if (title.isEmpty()) {
                Toast.makeText(activity, R.string.task_title_required, Toast.LENGTH_SHORT).show();
                return;
            }
            if (swReminder.isChecked()) {
                activity.requestNotificationPermissionIfNeeded();
            }

            working.title = title;
            working.description = etDesc.getText().toString().trim();
            working.taskType = selectedType[0];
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

    private static String normalizeType(String type) {
        if (TaskItem.TYPE_ASSIGNMENT.equals(type)) {
            return TaskItem.TYPE_ASSIGNMENT;
        }
        if (TaskItem.TYPE_EXAM.equals(type)) {
            return TaskItem.TYPE_EXAM;
        }
        return TaskItem.TYPE_DAILY;
    }

    private static void styleTypeOption(
            BaseActivity ctx,
            TextView btn,
            String typeKey,
            boolean selected) {
        int typeColor = TaskCardRenderer.resolveTaskTypeColor(ctx, typeKey);
        if (selected) {
            btn.setBackground(UiStyleUtils.makeRoundedRect(ctx, typeColor, 11f, 0));
            btn.setTextColor(0xFFFFFFFF);
        } else {
            btn.setBackground(UiStyleUtils.makeRoundedRect(
                    ctx,
                    (typeColor & 0x00FFFFFF) | 0x16000000,
                    11f,
                    (typeColor & 0x00FFFFFF) | 0x55000000
            ));
            btn.setTextColor(typeColor);
        }
    }

    private static int findCategoryIndex(String categoryKey) {
        for (int i = 0; i < CATEGORY_KEYS.length; i++) {
            if (CATEGORY_KEYS[i].equals(categoryKey)) {
                return i;
            }
        }
        return 0;
    }
}
