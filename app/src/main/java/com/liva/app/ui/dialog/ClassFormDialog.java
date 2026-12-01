package com.liva.app.ui.dialog;

import android.app.AlertDialog;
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
import com.liva.app.model.CourseClassItem;
import com.liva.app.ui.BaseActivity;
import com.liva.app.util.DateTimeUtils;
import com.liva.app.util.LocaleHelper;

/**
 * Add / Edit dialog for Weekly University Class Schedule entries ("برنامه هفتگی").
 */
public final class ClassFormDialog {

    public interface OnClassSavedListener {
        void onClassSaved(CourseClassItem savedItem);
    }

    private ClassFormDialog() {
    }

    public static void show(
            BaseActivity activity,
            CourseClassItem existingOrNull,
            int defaultDayIndex,
            OnClassSavedListener onSaved) {

        boolean isEdit = existingOrNull != null;
        UserPreferences prefs = new UserPreferences(activity);

        View view = LayoutInflater.from(activity).inflate(R.layout.dialog_class_form, null);
        TextView tvTitle = view.findViewById(R.id.tv_class_dialog_title);
        EditText etName = view.findViewById(R.id.et_class_name);
        Spinner spDay = view.findViewById(R.id.sp_class_day);
        EditText etProf = view.findViewById(R.id.et_class_prof);
        TextView btnStart = view.findViewById(R.id.btn_class_start_time);
        TextView btnEnd = view.findViewById(R.id.btn_class_end_time);
        EditText etBuilding = view.findViewById(R.id.et_class_building);
        EditText etRoom = view.findViewById(R.id.et_class_room);
        EditText etProfId = view.findViewById(R.id.et_class_prof_id);
        EditText etLink = view.findViewById(R.id.et_class_link);
        TextView btnCancel = view.findViewById(R.id.btn_class_cancel);
        TextView btnSave = view.findViewById(R.id.btn_class_save);

        tvTitle.setText(isEdit ? R.string.schedule_edit_class : R.string.schedule_add_class);

        String[] dayLabels = new String[7];
        for (int i = 0; i < 7; i++) {
            dayLabels[i] = LocaleHelper.getClassDayLabel(activity, i);
        }
        spDay.setAdapter(new ArrayAdapter<>(
                activity, android.R.layout.simple_spinner_dropdown_item, dayLabels));

        final CourseClassItem working = isEdit ? existingOrNull : new CourseClassItem();
        int initialDay = isEdit
                ? Math.max(0, Math.min(6, working.dayOfWeek))
                : (defaultDayIndex >= 0 && defaultDayIndex <= 6 ? defaultDayIndex : 0);
        spDay.setSelection(initialDay);

        final String[] startHm = {
                (isEdit && working.startTime != null && !working.startTime.isEmpty())
                        ? working.startTime
                        : "08:00"
        };
        final String[] endHm = {
                (isEdit && working.endTime != null && !working.endTime.isEmpty())
                        ? working.endTime
                        : "09:30"
        };

        if (isEdit) {
            etName.setText(working.courseName);
            etProf.setText(working.professorName);
            etBuilding.setText(working.building);
            etRoom.setText(working.roomNumber);
            etProfId.setText(working.professorId);
            etLink.setText(working.channelLink);
        }

        btnStart.setText(DateTimeUtils.formatTime(activity, startHm[0]));
        btnEnd.setText(DateTimeUtils.formatTime(activity, endHm[0]));

        boolean is24h = prefs.isUse24HourFormat();

        btnStart.setOnClickListener(v -> {
            int[] hm = DateTimeUtils.parseTime(startHm[0]);
            new TimePickerDialog(activity, (picker, h, m) -> {
                startHm[0] = DateTimeUtils.toTime24(h, m);
                btnStart.setText(DateTimeUtils.formatTime(activity, startHm[0]));
                int[] endParsed = DateTimeUtils.parseTime(endHm[0]);
                if (endParsed[0] * 60 + endParsed[1] <= h * 60 + m) {
                    int endTotal = Math.min(23 * 60 + 59, h * 60 + m + 90);
                    endHm[0] = DateTimeUtils.toTime24(endTotal / 60, endTotal % 60);
                    btnEnd.setText(DateTimeUtils.formatTime(activity, endHm[0]));
                }
            }, hm[0], hm[1], is24h).show();
        });

        btnEnd.setOnClickListener(v -> {
            int[] hm = DateTimeUtils.parseTime(endHm[0]);
            new TimePickerDialog(activity, (picker, h, m) -> {
                endHm[0] = DateTimeUtils.toTime24(h, m);
                btnEnd.setText(DateTimeUtils.formatTime(activity, endHm[0]));
            }, hm[0], hm[1], is24h).show();
        });

        AlertDialog dialog = new AlertDialog.Builder(activity, R.style.Theme_Liva_Dialog)
                .setView(view)
                .create();

        btnCancel.setOnClickListener(v -> dialog.dismiss());

        btnSave.setOnClickListener(v -> {
            String courseName = etName.getText().toString().trim();
            if (courseName.isEmpty()) {
                Toast.makeText(activity, R.string.class_name_required, Toast.LENGTH_SHORT).show();
                return;
            }
            int dayIdx = spDay.getSelectedItemPosition();
            working.courseName = courseName;
            working.dayOfWeek = dayIdx;
            working.professorName = etProf.getText().toString().trim();
            working.startTime = startHm[0];
            working.endTime = endHm[0];
            working.building = etBuilding.getText().toString().trim();
            working.roomNumber = etRoom.getText().toString().trim();
            working.professorId = etProfId.getText().toString().trim();
            working.channelLink = etLink.getText().toString().trim();
            if (!isEdit) {
                working.colorIndex = dayIdx % 6;
            }

            LivaRepository.getInstance(activity).saveCourseClass(working);
            Toast.makeText(activity, R.string.class_saved, Toast.LENGTH_SHORT).show();
            dialog.dismiss();
            if (onSaved != null) {
                onSaved.onClassSaved(working);
            }
        });

        dialog.show();
    }
}
