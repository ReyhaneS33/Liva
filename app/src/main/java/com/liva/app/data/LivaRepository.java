package com.liva.app.data;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.net.Uri;
import android.provider.OpenableColumns;
import android.text.TextUtils;
import android.webkit.MimeTypeMap;

import com.liva.app.R;
import com.liva.app.model.CalendarEvent;
import com.liva.app.model.CourseClassItem;
import com.liva.app.model.CourseFileItem;
import com.liva.app.model.CourseFolderSummary;
import com.liva.app.model.TaskItem;
import com.liva.app.notification.ReminderScheduler;
import com.liva.app.util.DateTimeUtils;
import com.liva.app.util.FileUtils;
import com.liva.app.util.LocaleHelper;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Local repository managing tasks (daily, assignments, exams), calendar events,
 * weekly university classes, and per-course files/photos ordered by class schedule.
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

    public CourseClassItem getCourseClassById(long id) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        try (Cursor c = db.query(LivaDatabaseHelper.TABLE_CLASSES, null, "id = ?",
                new String[]{String.valueOf(id)}, null, null, null)) {
            if (c.moveToFirst()) {
                return readCourseClass(c);
            }
        }
        return null;
    }

    public long saveCourseClass(CourseClassItem item) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        long now = System.currentTimeMillis();

        String oldCourseKey = null;
        if (item.id > 0) {
            CourseClassItem prev = getCourseClassById(item.id);
            if (prev != null) {
                oldCourseKey = CourseFileItem.normalizeCourseKey(prev.courseName);
            }
        }

        String cleanedName = item.courseName == null ? "" : item.courseName.trim();
        String newCourseKey = CourseFileItem.normalizeCourseKey(cleanedName);

        ContentValues cv = new ContentValues();
        cv.put("course_name", cleanedName);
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
            // Keep linked files attached if the course was renamed and no other session uses the old name
            if (oldCourseKey != null && !oldCourseKey.equals(newCourseKey)
                    && !hasAnyClassWithCourseKey(oldCourseKey)) {
                ContentValues fileUpdate = new ContentValues();
                fileUpdate.put("course_key", newCourseKey);
                db.update(LivaDatabaseHelper.TABLE_COURSE_FILES, fileUpdate,
                        "course_key = ?", new String[]{oldCourseKey});
            }
        } else {
            cv.put("created_at", now);
            item.createdAt = now;
            item.id = db.insert(LivaDatabaseHelper.TABLE_CLASSES, null, cv);
        }
        return item.id;
    }

    public void deleteCourseClass(long id) {
        CourseClassItem target = getCourseClassById(id);
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.delete(LivaDatabaseHelper.TABLE_CLASSES, "id = ?", new String[]{String.valueOf(id)});

        if (target != null) {
            String key = CourseFileItem.normalizeCourseKey(target.courseName);
            if (!hasAnyClassWithCourseKey(key)) {
                deleteAllFilesForCourseKey(key);
            }
        }
    }

    private boolean hasAnyClassWithCourseKey(String courseKey) {
        for (CourseClassItem c : getCourseClasses(-1)) {
            if (CourseFileItem.normalizeCourseKey(c.courseName).equals(courseKey)) {
                return true;
            }
        }
        return false;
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
    // Course Files & Ordered Course Folders (Linked to Weekly Schedule)
    // -------------------------------------------------------------------------

    /**
     * Returns all courses from the Weekly Schedule in exact schedule order
     * (day_of_week ASC, start_time ASC, id ASC), grouping multi-session courses cleanly.
     */
    public List<CourseFolderSummary> getOrderedCourseFolders(Context localizedContext) {
        List<CourseClassItem> orderedClasses = getCourseClasses(-1);
        Map<String, Integer> countsByKey = getFileCountsByCourseKey();

        LinkedHashMap<String, CourseFolderSummary> map = new LinkedHashMap<>();
        for (CourseClassItem cls : orderedClasses) {
            String key = CourseFileItem.normalizeCourseKey(cls.courseName);
            if (key.isEmpty()) {
                continue;
            }
            String slotLabel = LocaleHelper.getClassDayLabel(localizedContext, cls.dayOfWeek)
                    + " " + DateTimeUtils.formatTime(localizedContext, cls.startTime)
                    + "–" + DateTimeUtils.formatTime(localizedContext, cls.endTime);

            CourseFolderSummary existing = map.get(key);
            if (existing == null) {
                CourseFolderSummary folder = new CourseFolderSummary();
                folder.primaryClassId = cls.id;
                folder.courseKey = key;
                folder.courseName = cls.courseName;
                folder.professorName = cls.professorName == null ? "" : cls.professorName;
                folder.scheduleSummary = slotLabel;
                folder.colorIndex = cls.colorIndex;
                Integer cnt = countsByKey.get(key);
                folder.fileCount = cnt == null ? 0 : cnt;
                map.put(key, folder);
            } else {
                existing.scheduleSummary = existing.scheduleSummary + "  •  " + slotLabel;
                if (TextUtils.isEmpty(existing.professorName) && !TextUtils.isEmpty(cls.professorName)) {
                    existing.professorName = cls.professorName;
                }
            }
        }
        return new ArrayList<>(map.values());
    }

    private Map<String, Integer> getFileCountsByCourseKey() {
        Map<String, Integer> counts = new HashMap<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        try (Cursor c = db.rawQuery(
                "SELECT course_key, COUNT(*) FROM " + LivaDatabaseHelper.TABLE_COURSE_FILES
                        + " GROUP BY course_key", null)) {
            while (c.moveToNext()) {
                String k = c.getString(0);
                if (k != null) {
                    counts.put(k, c.getInt(1));
                }
            }
        }
        return counts;
    }

    public int getTotalCourseFilesCount() {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        try (Cursor c = db.rawQuery(
                "SELECT COUNT(*) FROM " + LivaDatabaseHelper.TABLE_COURSE_FILES, null)) {
            if (c.moveToFirst()) {
                return c.getInt(0);
            }
        }
        return 0;
    }

    public CourseFileItem importCourseFile(Uri sourceUri, long classId, String courseKey) {
        if (sourceUri == null || TextUtils.isEmpty(courseKey)) {
            return null;
        }
        ContentResolver resolver = appContext.getContentResolver();
        String rawName = null;
        try (Cursor c = resolver.query(sourceUri, null, null, null, null)) {
            if (c != null && c.moveToFirst()) {
                int nameIdx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (nameIdx >= 0 && !c.isNull(nameIdx)) {
                    rawName = c.getString(nameIdx);
                }
            }
        } catch (Exception ignored) {
        }

        String mimeType = resolver.getType(sourceUri);
        if (TextUtils.isEmpty(rawName)) {
            String ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType);
            rawName = "file_" + System.currentTimeMillis() + (ext != null ? ("." + ext) : "");
        }
        String safeDisplayName = FileUtils.sanitizeFileName(rawName);
        if (TextUtils.isEmpty(mimeType)) {
            int dot = safeDisplayName.lastIndexOf('.');
            if (dot >= 0 && dot < safeDisplayName.length() - 1) {
                String ext = safeDisplayName.substring(dot + 1).toLowerCase();
                mimeType = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext);
            }
            if (TextUtils.isEmpty(mimeType)) {
                mimeType = "application/octet-stream";
            }
        }

        File vaultDir = new File(appContext.getFilesDir(), "course_vault");
        if (!vaultDir.exists() && !vaultDir.mkdirs()) {
            return null;
        }

        String storedFileName = System.currentTimeMillis() + "_" + safeDisplayName;
        File destFile = new File(vaultDir, storedFileName);

        long totalCopied = 0L;
        try (InputStream in = resolver.openInputStream(sourceUri);
             FileOutputStream out = new FileOutputStream(destFile)) {
            if (in == null) {
                return null;
            }
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) {
                out.write(buf, 0, n);
                totalCopied += n;
            }
            out.flush();
        } catch (Exception e) {
            if (destFile.exists()) {
                //noinspection ResultOfMethodCallIgnored
                destFile.delete();
            }
            return null;
        }

        String category = FileUtils.classifyFile(mimeType, safeDisplayName);
        long now = System.currentTimeMillis();

        CourseFileItem item = new CourseFileItem();
        item.classId = classId;
        item.courseKey = courseKey;
        item.displayName = safeDisplayName;
        item.storedPath = destFile.getAbsolutePath();
        item.mimeType = mimeType;
        item.category = category;
        item.sizeBytes = totalCopied;
        item.createdAt = now;

        ContentValues cv = new ContentValues();
        cv.put("class_id", item.classId);
        cv.put("course_key", item.courseKey);
        cv.put("display_name", item.displayName);
        cv.put("stored_path", item.storedPath);
        cv.put("mime_type", item.mimeType);
        cv.put("category", item.category);
        cv.put("size_bytes", item.sizeBytes);
        cv.put("created_at", item.createdAt);

        SQLiteDatabase db = dbHelper.getWritableDatabase();
        item.id = db.insert(LivaDatabaseHelper.TABLE_COURSE_FILES, null, cv);
        return item;
    }

    public List<CourseFileItem> getFilesForCourse(String courseKey, String categoryFilter) {
        List<CourseFileItem> list = new ArrayList<>();
        if (TextUtils.isEmpty(courseKey)) {
            return list;
        }
        StringBuilder where = new StringBuilder("course_key = ?");
        List<String> args = new ArrayList<>();
        args.add(courseKey);

        if ("images".equals(categoryFilter)) {
            where.append(" AND category = ?");
            args.add(FileUtils.CAT_IMAGES);
        } else if ("docs".equals(categoryFilter)) {
            where.append(" AND category != ?");
            args.add(FileUtils.CAT_IMAGES);
        }

        SQLiteDatabase db = dbHelper.getReadableDatabase();
        try (Cursor c = db.query(
                LivaDatabaseHelper.TABLE_COURSE_FILES,
                null,
                where.toString(),
                args.toArray(new String[0]),
                null,
                null,
                "created_at DESC, id DESC")) {
            while (c.moveToNext()) {
                list.add(readCourseFile(c));
            }
        }
        return list;
    }

    public CourseFileItem getCourseFileById(long id) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        try (Cursor c = db.query(LivaDatabaseHelper.TABLE_COURSE_FILES, null, "id = ?",
                new String[]{String.valueOf(id)}, null, null, null)) {
            if (c.moveToFirst()) {
                return readCourseFile(c);
            }
        }
        return null;
    }

    public void renameCourseFile(long fileId, String newDisplayName) {
        if (TextUtils.isEmpty(newDisplayName)) {
            return;
        }
        ContentValues cv = new ContentValues();
        cv.put("display_name", FileUtils.sanitizeFileName(newDisplayName.trim()));
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.update(LivaDatabaseHelper.TABLE_COURSE_FILES, cv, "id = ?",
                new String[]{String.valueOf(fileId)});
    }

    public void deleteCourseFile(long fileId) {
        CourseFileItem existing = getCourseFileById(fileId);
        if (existing != null && !TextUtils.isEmpty(existing.storedPath)) {
            File f = new File(existing.storedPath);
            if (f.exists()) {
                //noinspection ResultOfMethodCallIgnored
                f.delete();
            }
        }
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.delete(LivaDatabaseHelper.TABLE_COURSE_FILES, "id = ?",
                new String[]{String.valueOf(fileId)});
    }

    private void deleteAllFilesForCourseKey(String courseKey) {
        for (CourseFileItem f : getFilesForCourse(courseKey, "all")) {
            deleteCourseFile(f.id);
        }
    }

    private CourseFileItem readCourseFile(Cursor c) {
        CourseFileItem item = new CourseFileItem();
        item.id = c.getLong(c.getColumnIndexOrThrow("id"));
        item.classId = c.getLong(c.getColumnIndexOrThrow("class_id"));
        item.courseKey = c.getString(c.getColumnIndexOrThrow("course_key"));
        item.displayName = c.getString(c.getColumnIndexOrThrow("display_name"));
        item.storedPath = c.getString(c.getColumnIndexOrThrow("stored_path"));
        item.mimeType = c.getString(c.getColumnIndexOrThrow("mime_type"));
        item.category = c.getString(c.getColumnIndexOrThrow("category"));
        item.sizeBytes = c.getLong(c.getColumnIndexOrThrow("size_bytes"));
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

        File vaultDir = new File(appContext.getFilesDir(), "course_vault");
        if (vaultDir.exists() && vaultDir.isDirectory()) {
            File[] children = vaultDir.listFiles();
            if (children != null) {
                for (File child : children) {
                    //noinspection ResultOfMethodCallIgnored
                    child.delete();
                }
            }
        }

        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.delete(LivaDatabaseHelper.TABLE_TASKS, null, null);
        db.delete(LivaDatabaseHelper.TABLE_EVENTS, null, null);
        db.delete(LivaDatabaseHelper.TABLE_CLASSES, null, null);
        db.delete(LivaDatabaseHelper.TABLE_COURSE_FILES, null, null);

        new UserPreferences(appContext).resetProfileData();
    }
}
