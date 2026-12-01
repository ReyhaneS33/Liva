package com.liva.app.data;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

/**
 * Local SQLite database helper for Liva's tasks, notes, calendar events, and weekly classes.
 */
public class LivaDatabaseHelper extends SQLiteOpenHelper {

    public static final String DB_NAME = "liva_offline.db";
    public static final int DB_VERSION = 2;

    public static final String TABLE_TASKS = "tasks";
    public static final String TABLE_NOTES = "notes";
    public static final String TABLE_EVENTS = "events";
    public static final String TABLE_CLASSES = "weekly_classes";

    private static LivaDatabaseHelper instance;

    public static synchronized LivaDatabaseHelper getInstance(Context context) {
        if (instance == null) {
            instance = new LivaDatabaseHelper(context.getApplicationContext());
        }
        return instance;
    }

    private LivaDatabaseHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE_TASKS + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "title TEXT NOT NULL, "
                + "description TEXT, "
                + "task_type TEXT NOT NULL DEFAULT 'daily', "
                + "category TEXT NOT NULL DEFAULT 'personal', "
                + "priority INTEGER NOT NULL DEFAULT 2, "
                + "due_date TEXT, "
                + "due_time TEXT, "
                + "due_millis INTEGER NOT NULL DEFAULT 0, "
                + "completed INTEGER NOT NULL DEFAULT 0, "
                + "has_reminder INTEGER NOT NULL DEFAULT 0, "
                + "created_at INTEGER NOT NULL, "
                + "updated_at INTEGER NOT NULL"
                + ")");

        db.execSQL("CREATE INDEX idx_tasks_due_date ON " + TABLE_TASKS + "(due_date)");
        db.execSQL("CREATE INDEX idx_tasks_completed ON " + TABLE_TASKS + "(completed)");

        db.execSQL("CREATE TABLE " + TABLE_NOTES + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "title TEXT, "
                + "content TEXT, "
                + "color_index INTEGER NOT NULL DEFAULT 0, "
                + "pinned INTEGER NOT NULL DEFAULT 0, "
                + "created_at INTEGER NOT NULL, "
                + "updated_at INTEGER NOT NULL"
                + ")");

        db.execSQL("CREATE INDEX idx_notes_updated ON " + TABLE_NOTES + "(pinned DESC, updated_at DESC)");

        db.execSQL("CREATE TABLE " + TABLE_EVENTS + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "title TEXT NOT NULL, "
                + "description TEXT, "
                + "location TEXT, "
                + "event_date TEXT NOT NULL, "
                + "start_time TEXT, "
                + "end_time TEXT, "
                + "trigger_millis INTEGER NOT NULL DEFAULT 0, "
                + "reminder_minutes INTEGER NOT NULL DEFAULT -1, "
                + "color_index INTEGER NOT NULL DEFAULT 0, "
                + "created_at INTEGER NOT NULL"
                + ")");

        db.execSQL("CREATE INDEX idx_events_date ON " + TABLE_EVENTS + "(event_date)");

        createWeeklyClassesTable(db);
    }

    private void createWeeklyClassesTable(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_CLASSES + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "course_name TEXT NOT NULL, "
                + "day_of_week INTEGER NOT NULL DEFAULT 0, "
                + "professor_name TEXT, "
                + "start_time TEXT, "
                + "end_time TEXT, "
                + "building TEXT, "
                + "room_number TEXT, "
                + "professor_id TEXT, "
                + "channel_link TEXT, "
                + "color_index INTEGER NOT NULL DEFAULT 0, "
                + "created_at INTEGER NOT NULL"
                + ")");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_classes_day ON "
                + TABLE_CLASSES + "(day_of_week, start_time)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            try {
                db.execSQL("ALTER TABLE " + TABLE_TASKS
                        + " ADD COLUMN task_type TEXT NOT NULL DEFAULT 'daily'");
            } catch (Exception ignored) {
            }
            createWeeklyClassesTable(db);
            db.execSQL("DROP TABLE IF EXISTS managed_files");
        }
    }
}
