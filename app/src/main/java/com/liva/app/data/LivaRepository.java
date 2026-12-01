package com.liva.app.data;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.net.Uri;
import android.provider.OpenableColumns;

import com.liva.app.R;
import com.liva.app.model.CalendarEvent;
import com.liva.app.model.ManagedFileItem;
import com.liva.app.model.NoteItem;
import com.liva.app.model.TaskItem;
import com.liva.app.notification.ReminderScheduler;
import com.liva.app.util.DateTimeUtils;
import com.liva.app.util.FileUtils;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Offline local repository managing tasks, notes, calendar events, and managed vault files.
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

    public File getVaultDirectory() {
        File dir = new File(appContext.getFilesDir(), "vault");
        if (!dir.exists()) {
            //noinspection ResultOfMethodCallIgnored
            dir.mkdirs();
        }
        return dir;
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
        t1.category = "work";
        t1.priority = 3;
        t1.dueDate = today;
        t1.dueTime = "10:00";
        t1.completed = true;
        t1.hasReminder = false;
        saveTask(t1);

        TaskItem t2 = new TaskItem();
        t2.title = localizedContext.getString(R.string.sample_task_2_title);
        t2.description = localizedContext.getString(R.string.sample_task_2_desc);
        t2.category = "health";
        t2.priority = 2;
        t2.dueDate = today;
        t2.dueTime = "18:00";
        t2.completed = false;
        t2.hasReminder = false;
        saveTask(t2);

        TaskItem t3 = new TaskItem();
        t3.title = localizedContext.getString(R.string.sample_task_3_title);
        t3.description = localizedContext.getString(R.string.sample_task_3_desc);
        t3.category = "finance";
        t3.priority = 2;
        t3.dueDate = today;
        t3.dueTime = "20:00";
        t3.completed = false;
        t3.hasReminder = false;
        saveTask(t3);

        NoteItem n1 = new NoteItem();
        n1.title = localizedContext.getString(R.string.sample_note_1_title);
        n1.content = localizedContext.getString(R.string.sample_note_1_body);
        n1.colorIndex = 1;
        n1.pinned = true;
        saveNote(n1);

        NoteItem n2 = new NoteItem();
        n2.title = localizedContext.getString(R.string.sample_note_2_title);
        n2.content = localizedContext.getString(R.string.sample_note_2_body);
        n2.colorIndex = 2;
        n2.pinned = false;
        saveNote(n2);

        CalendarEvent ev = new CalendarEvent();
        ev.title = localizedContext.getString(R.string.sample_event_1_title);
        ev.location = localizedContext.getString(R.string.sample_event_1_loc);
        ev.description = localizedContext.getString(R.string.sample_event_1_desc);
        ev.eventDate = today;
        ev.startTime = "17:00";
        ev.endTime = "17:45";
        ev.reminderMinutes = -1;
        ev.colorIndex = 0;
        saveEvent(ev);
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
        task.dueMillis = DateTimeUtils.computeEpochMillis(task.dueDate, task.dueTime);

        ContentValues cv = new ContentValues();
        cv.put("title", task.title == null ? "" : task.title.trim());
        cv.put("description", task.description == null ? "" : task.description.trim());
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
        List<TaskItem> all = getTasks("completed", null, null);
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

    public List<TaskItem> getTasks(String statusFilter, String categoryFilter, String searchQuery) {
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

        if (categoryFilter != null && !categoryFilter.isEmpty() && !"all".equals(categoryFilter)) {
            where.append(" AND category = ?");
            args.add(categoryFilter);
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

    private TaskItem readTask(Cursor c) {
        TaskItem t = new TaskItem();
        t.id = c.getLong(c.getColumnIndexOrThrow("id"));
        t.title = c.getString(c.getColumnIndexOrThrow("title"));
        t.description = c.getString(c.getColumnIndexOrThrow("description"));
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

    public CalendarEvent getEventById(long id) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        try (Cursor c = db.query(LivaDatabaseHelper.TABLE_EVENTS, null, "id = ?",
                new String[]{String.valueOf(id)}, null, null, null)) {
            if (c.moveToFirst()) {
                return readEvent(c);
            }
        }
        return null;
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

    public int getUpcomingEventsCount() {
        String today = DateTimeUtils.todayIso();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        try (Cursor c = db.rawQuery(
                "SELECT COUNT(*) FROM " + LivaDatabaseHelper.TABLE_EVENTS + " WHERE event_date >= ?",
                new String[]{today})) {
            if (c.moveToFirst()) {
                return c.getInt(0);
            }
        }
        return 0;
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
    // Managed Files Vault
    // -------------------------------------------------------------------------

    public ManagedFileItem importFileFromUri(Uri uri) throws Exception {
        ContentResolver resolver = appContext.getContentResolver();
        String displayName = null;
        long reportedSize = -1;

        try (Cursor cursor = resolver.query(uri, null, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (nameIdx >= 0 && !cursor.isNull(nameIdx)) {
                    displayName = cursor.getString(nameIdx);
                }
                int sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE);
                if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                    reportedSize = cursor.getLong(sizeIdx);
                }
            }
        }

        if (displayName == null || displayName.trim().isEmpty()) {
            String lastSeg = uri.getLastPathSegment();
            displayName = (lastSeg == null || lastSeg.isEmpty())
                    ? ("file_" + System.currentTimeMillis())
                    : lastSeg;
        }
        String safeName = FileUtils.sanitizeFileName(displayName);
        String mimeType = resolver.getType(uri);
        if (mimeType == null || mimeType.isEmpty()) {
            mimeType = "application/octet-stream";
        }

        File vaultDir = getVaultDirectory();
        String uniqueStoredName = System.currentTimeMillis() + "_" + safeName;
        File targetFile = new File(vaultDir, uniqueStoredName);

        long copiedBytes = 0;
        try (InputStream in = resolver.openInputStream(uri);
             FileOutputStream out = new FileOutputStream(targetFile)) {
            if (in == null) {
                throw new IllegalStateException("Cannot open selected URI stream");
            }
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
                copiedBytes += read;
            }
            out.flush();
        }

        ManagedFileItem item = new ManagedFileItem();
        item.displayName = displayName;
        item.mimeType = mimeType;
        item.fileCategory = FileUtils.classifyFile(mimeType, displayName);
        item.sizeBytes = copiedBytes > 0 ? copiedBytes : Math.max(0, reportedSize);
        item.localPath = targetFile.getAbsolutePath();
        item.sourceUri = uri.toString();
        item.addedAt = System.currentTimeMillis();

        ContentValues cv = new ContentValues();
        cv.put("display_name", item.displayName);
        cv.put("mime_type", item.mimeType);
        cv.put("file_category", item.fileCategory);
        cv.put("size_bytes", item.sizeBytes);
        cv.put("local_path", item.localPath);
        cv.put("source_uri", item.sourceUri);
        cv.put("added_at", item.addedAt);

        SQLiteDatabase db = dbHelper.getWritableDatabase();
        item.id = db.insert(LivaDatabaseHelper.TABLE_FILES, null, cv);
        return item;
    }

    public List<ManagedFileItem> getManagedFiles(String categoryFilter, String searchQuery) {
        List<ManagedFileItem> list = new ArrayList<>();
        StringBuilder where = new StringBuilder("1=1");
        List<String> args = new ArrayList<>();

        if (categoryFilter != null && !categoryFilter.isEmpty() && !"all".equals(categoryFilter)) {
            where.append(" AND file_category = ?");
            args.add(categoryFilter);
        }
        if (searchQuery != null && !searchQuery.trim().isEmpty()) {
            where.append(" AND display_name LIKE ?");
            args.add("%" + searchQuery.trim() + "%");
        }

        SQLiteDatabase db = dbHelper.getReadableDatabase();
        try (Cursor c = db.query(
                LivaDatabaseHelper.TABLE_FILES,
                null,
                where.toString(),
                args.toArray(new String[0]),
                null,
                null,
                "added_at DESC")) {
            while (c.moveToNext()) {
                list.add(readFileItem(c));
            }
        }
        return list;
    }

    public ManagedFileItem getManagedFileById(long id) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        try (Cursor c = db.query(LivaDatabaseHelper.TABLE_FILES, null, "id = ?",
                new String[]{String.valueOf(id)}, null, null, null)) {
            if (c.moveToFirst()) {
                return readFileItem(c);
            }
        }
        return null;
    }

    public void deleteManagedFile(long id) {
        ManagedFileItem existing = getManagedFileById(id);
        if (existing != null && existing.localPath != null && !existing.localPath.isEmpty()) {
            File f = new File(existing.localPath);
            if (f.exists()) {
                //noinspection ResultOfMethodCallIgnored
                f.delete();
            }
        }
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.delete(LivaDatabaseHelper.TABLE_FILES, "id = ?", new String[]{String.valueOf(id)});
    }

    public long[] getFilesCountAndBytes() {
        long count = 0;
        long totalBytes = 0;
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        try (Cursor c = db.rawQuery(
                "SELECT COUNT(*), SUM(size_bytes) FROM " + LivaDatabaseHelper.TABLE_FILES, null)) {
            if (c.moveToFirst()) {
                count = c.getLong(0);
                totalBytes = c.isNull(1) ? 0L : c.getLong(1);
            }
        }
        return new long[]{count, totalBytes};
    }

    private ManagedFileItem readFileItem(Cursor c) {
        ManagedFileItem m = new ManagedFileItem();
        m.id = c.getLong(c.getColumnIndexOrThrow("id"));
        m.displayName = c.getString(c.getColumnIndexOrThrow("display_name"));
        m.mimeType = c.getString(c.getColumnIndexOrThrow("mime_type"));
        m.fileCategory = c.getString(c.getColumnIndexOrThrow("file_category"));
        m.sizeBytes = c.getLong(c.getColumnIndexOrThrow("size_bytes"));
        m.localPath = c.getString(c.getColumnIndexOrThrow("local_path"));
        m.sourceUri = c.getString(c.getColumnIndexOrThrow("source_uri"));
        m.addedAt = c.getLong(c.getColumnIndexOrThrow("added_at"));
        return m;
    }

    // -------------------------------------------------------------------------
    // Reschedule All Future Alarms & Full Local Reset
    // -------------------------------------------------------------------------

    public void rescheduleAllActiveReminders() {
        long now = System.currentTimeMillis();
        for (TaskItem t : getTasks("pending", null, null)) {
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
        for (TaskItem t : getTasks("all", null, null)) {
            ReminderScheduler.cancelTaskReminder(appContext, t.id);
        }
        for (CalendarEvent e : getUpcomingEvents(1000)) {
            ReminderScheduler.cancelEventReminder(appContext, e.id);
        }

        File vaultDir = getVaultDirectory();
        File[] files = vaultDir.listFiles();
        if (files != null) {
            for (File f : files) {
                //noinspection ResultOfMethodCallIgnored
                f.delete();
            }
        }

        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.delete(LivaDatabaseHelper.TABLE_TASKS, null, null);
        db.delete(LivaDatabaseHelper.TABLE_NOTES, null, null);
        db.delete(LivaDatabaseHelper.TABLE_EVENTS, null, null);
        db.delete(LivaDatabaseHelper.TABLE_FILES, null, null);

        new UserPreferences(appContext).resetProfileData();
    }
}
