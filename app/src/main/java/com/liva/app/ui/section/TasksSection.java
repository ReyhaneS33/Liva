package com.liva.app.ui.section;

import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.liva.app.R;
import com.liva.app.data.LivaRepository;
import com.liva.app.model.TaskItem;
import com.liva.app.ui.MainActivity;
import com.liva.app.ui.dialog.TaskFormDialog;
import com.liva.app.util.UiStyleUtils;

import java.util.List;

/**
 * Tasks & Reminders section controller:
 * - Status filter chips (All / Today / Pending / Completed)
 * - Task Type filter chips (All / Daily Task / Assignment / Exam)
 * - Each card rendered with colored vertical rounded bar + 3-dot Edit/Delete menu
 */
public final class TasksSection implements TaskCardRenderer.TaskCardCallbacks {

    private final MainActivity activity;
    private final LinearLayout containerStatusChips;
    private final LinearLayout containerTypeChips;
    private final LinearLayout containerTasksList;
    private final View viewEmpty;

    private String statusFilter = "all";
    private String typeFilter = "all";
    private String searchQuery = "";

    public TasksSection(MainActivity activity, View root) {
        this.activity = activity;

        EditText etSearch = root.findViewById(R.id.et_tasks_search);
        containerStatusChips = root.findViewById(R.id.container_task_status_chips);
        containerTypeChips = root.findViewById(R.id.container_task_type_chips);
        containerTasksList = root.findViewById(R.id.container_tasks_list);
        viewEmpty = root.findViewById(R.id.view_tasks_empty);

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchQuery = s == null ? "" : s.toString();
                renderListOnly();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        buildFilterChips();
    }

    public void openNewTaskDialog() {
        String preset = "all".equals(typeFilter) ? TaskItem.TYPE_DAILY : typeFilter;
        TaskFormDialog.show(activity, null, preset, activity::refreshAllSections);
    }

    public void refresh() {
        buildFilterChips();
        renderListOnly();
    }

    private void buildFilterChips() {
        containerStatusChips.removeAllViews();
        String[] statusKeys = {"all", "today", "pending", "completed"};
        int[] statusLabels = {
                R.string.filter_all,
                R.string.filter_today,
                R.string.filter_pending,
                R.string.filter_completed
        };
        for (int i = 0; i < statusKeys.length; i++) {
            final String key = statusKeys[i];
            TextView chip = UiStyleUtils.buildFilterChip(
                    activity,
                    activity.getString(statusLabels[i]),
                    key.equals(statusFilter)
            );
            chip.setOnClickListener(v -> {
                statusFilter = key;
                buildFilterChips();
                renderListOnly();
            });
            containerStatusChips.addView(chip);
        }

        containerTypeChips.removeAllViews();
        String[] typeKeys = {
                "all",
                TaskItem.TYPE_DAILY,
                TaskItem.TYPE_ASSIGNMENT,
                TaskItem.TYPE_EXAM
        };
        int[] typeLabels = {
                R.string.filter_all,
                R.string.task_type_daily,
                R.string.task_type_assignment,
                R.string.task_type_exam
        };
        for (int i = 0; i < typeKeys.length; i++) {
            final String key = typeKeys[i];
            TextView chip = UiStyleUtils.buildFilterChip(
                    activity,
                    activity.getString(typeLabels[i]),
                    key.equals(typeFilter)
            );
            chip.setOnClickListener(v -> {
                typeFilter = key;
                buildFilterChips();
                renderListOnly();
            });
            containerTypeChips.addView(chip);
        }
    }

    private void renderListOnly() {
        containerTasksList.removeAllViews();
        List<TaskItem> items = LivaRepository.getInstance(activity)
                .getTasks(statusFilter, typeFilter, searchQuery);

        if (items.isEmpty()) {
            viewEmpty.setVisibility(View.VISIBLE);
            return;
        }
        viewEmpty.setVisibility(View.GONE);

        for (TaskItem item : items) {
            containerTasksList.addView(
                    TaskCardRenderer.buildTaskCard(activity, item, false, this)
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
}
