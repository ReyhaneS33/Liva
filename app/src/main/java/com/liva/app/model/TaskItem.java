package com.liva.app.model;

public class TaskItem {
    public static final String TYPE_DAILY = "daily";
    public static final String TYPE_ASSIGNMENT = "assignment";
    public static final String TYPE_EXAM = "exam";

    public long id;
    public String title;
    public String description;
    public String taskType; // daily, assignment, exam
    public String category; // work, personal, study, health, shopping, finance
    public int priority;    // 3 = High, 2 = Medium, 1 = Low
    public String dueDate;  // YYYY-MM-DD
    public String dueTime;  // HH:mm or empty
    public long dueMillis;
    public boolean completed;
    public boolean hasReminder;
    public long createdAt;
    public long updatedAt;

    public TaskItem() {
        this.taskType = TYPE_DAILY;
        this.category = "personal";
        this.priority = 2;
        this.dueDate = "";
        this.dueTime = "";
    }

    public boolean isValid() {
        return title != null && !title.trim().isEmpty();
    }
}
