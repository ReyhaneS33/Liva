package com.liva.app.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.liva.app.R;
import com.liva.app.model.CalendarEvent;
import com.liva.app.model.CourseClassItem;
import com.liva.app.model.NoteItem;
import com.liva.app.model.TaskItem;
import com.liva.app.notification.ReminderScheduler;
import com.liva.app.util.DateTimeUtils;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Local repository managing tasks (daily, assignments, exams), notes, calendar events,
 * and the weekly university class schedule.
 */
public class LivaRepository {

    private static LivaRepository instance;

    private final Context appContext;
    private final LivaDatabaseHelper dbHelper;

    public static synchronized LivaRepository getInstance(Context context) {
        if (instance == null) {
            instance = new LivaRepository(context.getApplicationContext());
        }
        return instance;
    }

    private LivaRepository(Context context) {
        this.appContext = context;
        this.dbHelper = LivaDatabaseHelper.getInstance(context);
    }

    // -------------------------------------------------------------------------
    // First-Run Starter Sample Data
    // -------------------------------------------------------------------------

    public void ensureStarterDataIfNeeded(Context localizedContext) {
        UserPreferences prefs = new UserPreferences(appContext);
        if (prefs.isStarterDataSeeded()) {
            return;
        }
        prefs.setStarterDataSeeded(true);

        String today = DateTimeUtils.todayIso();

        TaskItem t1 = new TaskItem();
        t1.title = localizedContext.getString(R.string.sample_task_1_title);
        t1.description = localizedContext.getString(R.string.sample_task_1_desc);
        t1.taskType = TaskItem.TYPE_DAILY;
        t1.category = "study";
        t1.priority = 2;
        t1.dueDate = today;
        t1.dueTime = "16:00";
        t1.completed = false;
        saveTask(t1);

        TaskItem t2 = new TaskItem();
        t2.title = localizedContext.getString(R.string.sample_task_2_title);
        t2.description = localizedContext.getString(R.string.sample_task_2_desc);
        t2.taskType = TaskItem.TYPE_ASSIGNMENT;
        t2.category = "study";
        t2.priority = 3;
        t2.dueDate = today;
        t2.dueTime = "20:00";
        t2.completed = false;
        saveTask(t2);

        TaskItem t3 = new TaskItem();
        t3.title = localizedContext.getString(R.string.sample_task_3_title);
        t3.description = localizedContext.getString(R.string.sample_task_3_desc);
        t3.taskType = TaskItem.TYPE_EXAM;
        t3.category = "study";
        t3.priority = 3;
        t3.dueDate = today;
        t3.dueTime = "10:00";
        t3.completed = false;
        saveTask(t3);

        NoteItem n1 = new NoteItem();
        n1.title = localizedContext.getString(R.string.sample_note_1_title);
        n1.content = localizedContext.getString(R.string.sample_note_1_body);
        n1.colorIndex = 1;
        n1.pinned = true;
        saveNote(n1);

        CourseClassItem c1 = new CourseClassItem();
        c1.courseName = localizedContext.getString(R.string.sample_class_1_name);
        c1.dayOfWeek = 0; // Saturday
        c1.professorName = localizedContext.getString(R.string.sample_class_1_prof);
        c1.startTime = "08:00";
        c1.endTime = "10:00";
        c1.building = localizedContext.getString(R.string.sample_class_1_bldg);
        c1.roomNumber = "204";
        c1.professorId = "@dr_ahmadi";
        c1.channelLink = "";
        c1.colorIndex = 0;
        saveCourseClass(c1);
    }

    // -------------------------------------------------------------------------
    // Tasks CRUD & Filtering
    // -------------------------------------------------------------------------

    public long saveTask(TaskItem task) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        long now = System.currentTimeMillis();
        if (task.dueDate == null || task.dueDate.isEmpty()) {
            task.dueDate = DateTimeUtils.todayIso();
        }
        if (task.taskType == null || task.taskType.isEmpty()) {
            task.taskType = TaskItem.TYPE_DAILY;
        }
        task.dueMillis = DateTimeUtils.computeEpochMillis(task.dueDate, task.dueTime);

        ContentValues cv = new ContentValues();
        cv.put("title", task.title == null ? "" : task.title.trim());
        cv.put("description", task.description == null ? "" : task.description.trim());
        cv.put("task_type", task.taskType);
        cv.put("category", task.category == null ? "personal" : task.category);
        cv.put("priority", task.priority);
        cv.put("due_date", task.dueDate);
        cv.put("due_time", task.dueTime == null ? "" : task.dueTime);
        cv.put("due_millis", task.dueMillis);
        cv.put("completed", task.completed ? 1 : 0);
        cv.put("has_reminder", task.hasReminder ? 1 : 0);
        cv.put("updated_at", now);

        if (task.id > 0) {
            db.update(LivaDatabaseHelper.TABLE_TASKS, cv, "id = ?",
                    new String[]{String.valueOf(task.id)});
        } else {
            cv.put("created_at", now);
            task.createdAt = now;
            task.id = db.insert(LivaDatabaseHelper.TABLE_TASKS, null, cv);
        }
        task.updatedAt = now;

        ReminderScheduler.syncTaskReminder(appContext, task);
        return task.id;
    }

    public void setTaskCompleted(long taskId, boolean completed) {
        TaskItem existing = getTaskById(taskId);
        if (existing == null) {
            return;
        }
        existing.completed = completed;
        saveTask(existing);
    }

    public void deleteTask(long taskId) {
        ReminderScheduler.cancelTaskReminder(appContext, taskId);
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.delete(LivaDatabaseHelper.TABLE_TASKS, "id = ?", new String[]{String.valueOf(taskId)});
    }

    public void clearCompletedTasks() {
        List<TaskItem> all = getTasks("completed", "all", null);
        for (TaskItem t : all) {
            ReminderScheduler.cancelTaskReminder(appContext, t.id);
        }
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.delete(LivaDatabaseHelper.TABLE_TASKS, "completed = 1", null);
    }

    public TaskItem getTaskById(long id) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        try (Cursor c = db.query(LivaDatabaseHelper.TABLE_TASKS, null, "id = ?",
                new String[]{String.valueOf(id)}, null, null, null)) {
            if (c.moveToFirst()) {
                return readTask(c);
            }
        }
        return null;
    }

    public List<TaskItem> getTasks(String statusFilter, String typeFilter, String searchQuery) {
        List<TaskItem> list = new ArrayList<>();
        StringBuilder where = new StringBuilder("1=1");
        List<String> args = new ArrayList<>();

        if ("today".equals(statusFilter)) {
            where.append(" AND due_date = ?");
            args.add(DateTimeUtils.todayIso());
        } else if ("pending".equals(statusFilter)) {
            where.append(" AND completed = 0");
        } else if ("completed".equals(statusFilter)) {
            where.append(" AND completed = 1");
        }

        if (typeFilter != null && !typeFilter.isEmpty() && !"all".equals(typeFilter)) {
            where.append(" AND task_type = ?");
            args.add(typeFilter);
        }

        if (searchQuery != null && !searchQuery.trim().isEmpty()) {
            String q = "%" + searchQuery.trim() + "%";
            where.append(" AND (title LIKE ? OR description LIKE ?)");
            args.add(q);
            args.add(q);
        }

        SQLiteDatabase db = dbHelper.getReadableDatabase();
        try (Cursor c = db.query(
                LivaDatabaseHelper.TABLE_TASKS,
                null,
                where.toString(),
                args.toArray(new String[0]),
                null,
                null,
                "completed ASC, priority DESC, due_millis ASC, id DESC")) {
            while (c.moveToNext()) {
                list.add(readTask(c));
            }
        }
        return list;
    }

    public List<TaskItem> getTasksForDate(String isoDate) {
        List<TaskItem> list = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        try (Cursor c = db.query(
                LivaDatabaseHelper.TABLE_TASKS,
                null,
                "due_date = ?",
                new String[]{isoDate},
                null,
                null,
                "completed ASC, priority DESC, due_millis ASC")) {
            while (c.moveToNext()) {
                list.add(readTask(c));
            }
        }
        return list;
    }

    public int[] getTaskCounts() {
        int total = 0;
        int completed = 0;
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        try (Cursor c = db.rawQuery(
                "SELECT COUNT(*), SUM(CASE WHEN completed = 1 THEN 1 ELSE 0 END) FROM "
                        + LivaDatabaseHelper.TABLE_TASKS, null)) {
            if (c.moveToFirst()) {
                total = c.getInt(0);
                completed = c.isNull(1) ? 0 : c.getInt(1);
            }
        }
        return new int[]{total, completed, Math.max(0, total - completed)};
    }

    public int getPendingAssignmentsAndExamsCount() {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        try (Cursor c = db.rawQuery(
                "SELECT COUNT(*) FROM " + LivaDatabaseHelper.TABLE_TASKS
                        + " WHERE completed = 0 AND task_type IN ('assignment', 'exam')", null)) {
            if (c.moveToFirst()) {
                return c.getInt(0);
            }
        }
        return 0;
    }

    private TaskItem readTask(Cursor c) {
        TaskItem t = new TaskItem();
        t.id = c.getLong(c.getColumnIndexOrThrow("id"));
        t.title = c.getString(c.getColumnIndexOrThrow("title"));
        t.description = c.getString(c.getColumnIndexOrThrow("description"));
        int typeCol = c.getColumnIndex("task_type");
        t.taskType = (typeCol >= 0 && !c.isNull(typeCol))
                ? c.getString(typeCol)
                : TaskItem.TYPE_DAILY;
        t.category = c.getString(c.getColumnIndexOrThrow("category"));
        t.priority = c.getInt(c.getColumnIndexOrThrow("priority"));
        t.dueDate = c.getString(c.getColumnIndexOrThrow("due_date"));
        t.dueTime = c.getString(c.getColumnIndexOrThrow("due_time"));
        t.dueMillis = c.getLong(c.getColumnIndexOrThrow("due_millis"));
        t.completed = c.getInt(c.getColumnIndexOrThrow("completed")) == 1;
        t.hasReminder = c.getInt(c.getColumnIndexOrThrow("has_reminder")) == 1;
        t.createdAt = c.getLong(c.getColumnIndexOrThrow("created_at"));
        t.updatedAt = c.getLong(c.getColumnIndexOrThrow("updated_at"));
        return t;
    }

    // -------------------------------------------------------------------------
    // Notes CRUD & Search
    // -------------------------------------------------------------------------

    public long saveNote(NoteItem note) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        long now = System.currentTimeMillis();

        ContentValues cv = new ContentValues();
        cv.put("title", note.title == null ? "" : note.title);
        cv.put("content", note.content == null ? "" : note.content);
        cv.put("color_index", note.colorIndex);
        cv.put("pinned", note.pinned ? 1 : 0);
        cv.put("updated_at", now);

        if (note.id > 0) {
            db.update(LivaDatabaseHelper.TABLE_NOTES, cv, "id = ?",
                    new String[]{String.valueOf(note.id)});
        } else {
            cv.put("created_at", now);
            note.createdAt = now;
            note.id = db.insert(LivaDatabaseHelper.TABLE_NOTES, null, cv);
        }
        note.updatedAt = now;
        return note.id;
    }

    public NoteItem getNoteById(long id) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        try (Cursor c = db.query(LivaDatabaseHelper.TABLE_NOTES, null, "id = ?",
                new String[]{String.valueOf(id)}, null, null, null)) {
            if (c.moveToFirst()) {
                return readNote(c);
            }
        }
        return null;
    }

    public void deleteNote(long id) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.delete(LivaDatabaseHelper.TABLE_NOTES, "id = ?", new String[]{String.valueOf(id)});
    }

    public List<NoteItem> getNotes(String searchQuery) {
        List<NoteItem> list = new ArrayList<>();
        String where = null;
        String[] args = null;
        if (searchQuery != null && !searchQuery.trim().isEmpty()) {
            String q = "%" + searchQuery.trim() + "%";
            where = "title LIKE ? OR content LIKE ?";
            args = new String[]{q, q};
        }
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        try (Cursor c = db.query(
                LivaDatabaseHelper.TABLE_NOTES,
                null,
                where,
                args,
                null,
                null,
                "pinned DESC, updated_at DESC")) {
            while (c.moveToNext()) {
                list.add(readNote(c));
            }
        }
        return list;
    }

    public int getNotesCount() {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        try (Cursor c = db.rawQuery("SELECT COUNT(*) FROM " + LivaDatabaseHelper.TABLE_NOTES, null)) {
            if (c.moveToFirst()) {
                return c.getInt(0);
            }
        }
        return 0;
    }

    private NoteItem readNote(Cursor c) {
        NoteItem n = new NoteItem();
        n.id = c.getLong(c.getColumnIndexOrThrow("id"));
        n.title = c.getString(c.getColumnIndexOrThrow("title"));
        n.content = c.getString(c.getColumnIndexOrThrow("content"));
        n.colorIndex = c.getInt(c.getColumnIndexOrThrow("color_index"));
        n.pinned = c.getInt(c.getColumnIndexOrThrow("pinned")) == 1;
        n.createdAt = c.getLong(c.getColumnIndexOrThrow("created_at"));
        n.updatedAt = c.getLong(c.getColumnIndexOrThrow("updated_at"));
        return n;
    }

    // -------------------------------------------------------------------------
    // Calendar Events CRUD & Reminders
    // -------------------------------------------------------------------------

    public long saveEvent(CalendarEvent event) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        long now = System.currentTimeMillis();
        if (event.eventDate == null || event.eventDate.isEmpty()) {
            event.eventDate = DateTimeUtils.todayIso();
        }
        long startMillis = DateTimeUtils.computeEpochMillis(event.eventDate, event.startTime);
        event.triggerMillis = event.reminderMinutes >= 0
                ? (startMillis - (event.reminderMinutes * 60_000L))
                : startMillis;

        ContentValues cv = new ContentValues();
        cv.put("title", event.title == null ? "" : event.title.trim());
        cv.put("description", event.description == null ? "" : event.description.trim());
        cv.put("location", event.location == null ? "" : event.location.trim());
        cv.put("event_date", event.eventDate);
        cv.put("start_time", event.startTime == null ? "09:00" : event.startTime);
        cv.put("end_time", event.endTime == null ? "10:00" : event.endTime);
        cv.put("trigger_millis", event.triggerMillis);
        cv.put("reminder_minutes", event.reminderMinutes);
        cv.put("color_index", event.colorIndex);

        if (event.id > 0) {
            db.update(LivaDatabaseHelper.TABLE_EVENTS, cv, "id = ?",
                    new String[]{String.valueOf(event.id)});
        } else {
            cv.put("created_at", now);
            event.createdAt = now;
            event.id = db.insert(LivaDatabaseHelper.TABLE_EVENTS, null, cv);
        }

        ReminderScheduler.syncEventReminder(appContext, event);
        return event.id;
    }

    public void deleteEvent(long eventId) {
        ReminderScheduler.cancelEventReminder(appContext, eventId);
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.delete(LivaDatabaseHelper.TABLE_EVENTS, "id = ?", new String[]{String.valueOf(eventId)});
    }

    public List<CalendarEvent> getEventsForDate(String isoDate) {
        List<CalendarEvent> list = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        try (Cursor c = db.query(
                LivaDatabaseHelper.TABLE_EVENTS,
                null,
                "event_date = ?",
                new String[]{isoDate},
                null,
                null,
                "start_time ASC, id ASC")) {
            while (c.moveToNext()) {
                list.add(readEvent(c));
            }
        }
        return list;
    }

    public List<CalendarEvent> getUpcomingEvents(int limit) {
        List<CalendarEvent> list = new ArrayList<>();
        String today = DateTimeUtils.todayIso();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        try (Cursor c = db.query(
                LivaDatabaseHelper.TABLE_EVENTS,
                null,
                "event_date >= ?",
                new String[]{today},
                null,
                null,
                "event_date ASC, start_time ASC",
                limit > 0 ? String.valueOf(limit) : null)) {
            while (c.moveToNext()) {
                list.add(readEvent(c));
            }
        }
        return list;
    }

    public Set<String> getScheduledIsoDatesBetween(String startIso, String endIso) {
        Set<String> dates = new HashSet<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        try (Cursor c = db.rawQuery(
                "SELECT DISTINCT event_date FROM " + LivaDatabaseHelper.TABLE_EVENTS
                        + " WHERE event_date >= ? AND event_date <= ?",
                new String[]{startIso, endIso})) {
            while (c.moveToNext()) {
                String d = c.getString(0);
                if (d != null) {
                    dates.add(d);
                }
            }
        }
        try (Cursor c = db.rawQuery(
                "SELECT DISTINCT due_date FROM " + LivaDatabaseHelper.TABLE_TASKS
                        + " WHERE completed = 0 AND due_date >= ? AND due_date <= ?",
                new String[]{startIso, endIso})) {
            while (c.moveToNext()) {
                String d = c.getString(0);
                if (d != null) {
                    dates.add(d);
                }
            }
        }
        return dates;
    }

    private CalendarEvent readEvent(Cursor c) {
        CalendarEvent e = new CalendarEvent();
        e.id = c.getLong(c.getColumnIndexOrThrow("id"));
        e.title = c.getString(c.getColumnIndexOrThrow("title"));
        e.description = c.getString(c.getColumnIndexOrThrow("description"));
        e.location = c.getString(c.getColumnIndexOrThrow("location"));
        e.eventDate = c.getString(c.getColumnIndexOrThrow("event_date"));
        e.startTime = c.getString(c.getColumnIndexOrThrow("start_time"));
        e.endTime = c.getString(c.getColumnIndexOrThrow("end_time"));
        e.triggerMillis = c.getLong(c.getColumnIndexOrThrow("trigger_millis"));
        e.reminderMinutes = c.getInt(c.getColumnIndexOrThrow("reminder_minutes"));
        e.colorIndex = c.getInt(c.getColumnIndexOrThrow("color_index"));
        e.createdAt = c.getLong(c.getColumnIndexOrThrow("created_at"));
        return e;
    }

    // -------------------------------------------------------------------------
    // Weekly University Class Schedule CRUD
    // -------------------------------------------------------------------------

    public long saveCourseClass(CourseClassItem item) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        long now = System.currentTimeMillis();

        ContentValues cv = new ContentValues();
        cv.put("course_name", item.courseName == null ? "" : item.courseName.trim());
        cv.put("day_of_week", item.dayOfWeek);
        cv.put("professor_name", item.professorName == null ? "" : item.professorName.trim());
        cv.put("start_time", item.startTime == null ? "08:00" : item.startTime.trim());
        cv.put("end_time", item.endTime == null ? "10:00" : item.endTime.trim());
        cv.put("building", item.building == null ? "" : item.building.trim());
        cv.put("room_number", item.roomNumber == null ? "" : item.roomNumber.trim());
        cv.put("professor_id", item.professorId == null ? "" : item.professorId.trim());
        cv.put("channel_link", item.channelLink == null ? "" : item.channelLink.trim());
        cv.put("color_index", item.colorIndex);

        if (item.id > 0) {
            db.update(LivaDatabaseHelper.TABLE_CLASSES, cv, "id = ?",
                    new String[]{String.valueOf(item.id)});
        } else {
            cv.put("created_at", now);
            item.createdAt = now;
            item.id = db.insert(LivaDatabaseHelper.TABLE_CLASSES, null, cv);
        }
        return item.id;
    }

    public void deleteCourseClass(long id) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.delete(LivaDatabaseHelper.TABLE_CLASSES, "id = ?", new String[]{String.valueOf(id)});
    }

    public List<CourseClassItem> getCourseClasses(int dayFilterOrNegative) {
        List<CourseClassItem> list = new ArrayList<>();
        String where = null;
        String[] args = null;
        if (dayFilterOrNegative >= 0) {
            where = "day_of_week = ?";
            args = new String[]{String.valueOf(dayFilterOrNegative)};
        }

        SQLiteDatabase db = dbHelper.getReadableDatabase();
        try (Cursor c = db.query(
                LivaDatabaseHelper.TABLE_CLASSES,
                null,
                where,
                args,
                null,
                null,
                "day_of_week ASC, start_time ASC, id ASC")) {
            while (c.moveToNext()) {
                list.add(readCourseClass(c));
            }
        }
        return list;
    }

    public int getWeeklyClassesCount() {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        try (Cursor c = db.rawQuery(
                "SELECT COUNT(*) FROM " + LivaDatabaseHelper.TABLE_CLASSES, null)) {
            if (c.moveToFirst()) {
                return c.getInt(0);
            }
        }
        return 0;
    }

    private CourseClassItem readCourseClass(Cursor c) {
        CourseClassItem item = new CourseClassItem();
        item.id = c.getLong(c.getColumnIndexOrThrow("id"));
        item.courseName = c.getString(c.getColumnIndexOrThrow("course_name"));
        item.dayOfWeek = c.getInt(c.getColumnIndexOrThrow("day_of_week"));
        item.professorName = c.getString(c.getColumnIndexOrThrow("professor_name"));
        item.startTime = c.getString(c.getColumnIndexOrThrow("start_time"));
        item.endTime = c.getString(c.getColumnIndexOrThrow("end_time"));
        item.building = c.getString(c.getColumnIndexOrThrow("building"));
        item.roomNumber = c.getString(c.getColumnIndexOrThrow("room_number"));
        item.professorId = c.getString(c.getColumnIndexOrThrow("professor_id"));
        item.channelLink = c.getString(c.getColumnIndexOrThrow("channel_link"));
        item.colorIndex = c.getInt(c.getColumnIndexOrThrow("color_index"));
        item.createdAt = c.getLong(c.getColumnIndexOrThrow("created_at"));
        return item;
    }

    // -------------------------------------------------------------------------
    // Reschedule All Future Alarms & Full Local Reset
    // -------------------------------------------------------------------------

    public void rescheduleAllActiveReminders() {
        long now = System.currentTimeMillis();
        for (TaskItem t : getTasks("pending", "all", null)) {
            if (t.hasReminder && t.dueMillis > now) {
                ReminderScheduler.syncTaskReminder(appContext, t);
            }
        }
        for (CalendarEvent e : getUpcomingEvents(200)) {
            if (e.reminderMinutes >= 0 && e.triggerMillis > now) {
                ReminderScheduler.syncEventReminder(appContext, e);
            }
        }
    }

    public void resetAllLocalData() {
        for (TaskItem t : getTasks("all", "all", null)) {
            ReminderScheduler.cancelTaskReminder(appContext, t.id);
        }
        for (CalendarEvent e : getUpcomingEvents(1000)) {
            ReminderScheduler.cancelEventReminder(appContext, e.id);
        }

        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.delete(LivaDatabaseHelper.TABLE_TASKS, null, null);
        db.delete(LivaDatabaseHelper.TABLE_NOTES, null, null);
        db.delete(LivaDatabaseHelper.TABLE_EVENTS, null, null);
        db.delete(LivaDatabaseHelper.TABLE_CLASSES, null, null);

        new UserPreferences(appContext).resetProfileData();
    }
}
