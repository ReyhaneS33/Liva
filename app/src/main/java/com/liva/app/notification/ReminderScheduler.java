package com.liva.app.notification;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

import com.liva.app.data.UserPreferences;
import com.liva.app.model.CalendarEvent;
import com.liva.app.model.TaskItem;

/**
 * Schedules and cancels local AlarmManager reminders for tasks and calendar events.
 */
public final class ReminderScheduler {

    public static final String EXTRA_TYPE = "extra_reminder_type";
    public static final String EXTRA_ITEM_ID = "extra_item_id";
    public static final String EXTRA_TITLE = "extra_title";
    public static final String EXTRA_SUBTITLE = "extra_subtitle";

    public static final String TYPE_TASK = "task";
    public static final String TYPE_EVENT = "event";

    private ReminderScheduler() {
    }

    public static void syncTaskReminder(Context context, TaskItem task) {
        if (task == null || task.id <= 0) {
            return;
        }
        cancelTaskReminder(context, task.id);

        UserPreferences prefs = new UserPreferences(context);
        if (!prefs.areNotificationsEnabled() || !prefs.areTaskRemindersEnabled()) {
            return;
        }
        if (task.completed || !task.hasReminder || task.dueMillis <= System.currentTimeMillis()) {
            return;
        }

        int requestCode = buildRequestCode(TYPE_TASK, task.id);
        PendingIntent pi = buildPendingIntent(
                context,
                requestCode,
                TYPE_TASK,
                task.id,
                task.title,
                task.description == null ? "" : task.description
        );
        scheduleAlarm(context, task.dueMillis, pi);
    }

    public static void cancelTaskReminder(Context context, long taskId) {
        int requestCode = buildRequestCode(TYPE_TASK, taskId);
        PendingIntent pi = buildPendingIntent(context, requestCode, TYPE_TASK, taskId, "", "");
        AlarmManager am = context.getSystemService(AlarmManager.class);
        if (am != null) {
            am.cancel(pi);
        }
    }

    public static void syncEventReminder(Context context, CalendarEvent event) {
        if (event == null || event.id <= 0) {
            return;
        }
        cancelEventReminder(context, event.id);

        UserPreferences prefs = new UserPreferences(context);
        if (!prefs.areNotificationsEnabled() || !prefs.areEventRemindersEnabled()) {
            return;
        }
        if (event.reminderMinutes < 0 || event.triggerMillis <= System.currentTimeMillis()) {
            return;
        }

        int requestCode = buildRequestCode(TYPE_EVENT, event.id);
        String subtitle = (event.location != null && !event.location.isEmpty())
                ? event.startTime + " • " + event.location
                : event.startTime;
        PendingIntent pi = buildPendingIntent(
                context,
                requestCode,
                TYPE_EVENT,
                event.id,
                event.title,
                subtitle
        );
        scheduleAlarm(context, event.triggerMillis, pi);
    }

    public static void cancelEventReminder(Context context, long eventId) {
        int requestCode = buildRequestCode(TYPE_EVENT, eventId);
        PendingIntent pi = buildPendingIntent(context, requestCode, TYPE_EVENT, eventId, "", "");
        AlarmManager am = context.getSystemService(AlarmManager.class);
        if (am != null) {
            am.cancel(pi);
        }
    }

    private static void scheduleAlarm(Context context, long triggerAtMillis, PendingIntent pi) {
        AlarmManager am = context.getSystemService(AlarmManager.class);
        if (am == null) {
            return;
        }
        try {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi);
        } catch (SecurityException ignored) {
            am.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi);
        }
    }

    private static int buildRequestCode(String type, long id) {
        int base = TYPE_TASK.equals(type) ? 100_000 : 200_000;
        return base + (int) (id % 90_000);
    }

    private static PendingIntent buildPendingIntent(
            Context context,
            int requestCode,
            String type,
            long id,
            String title,
            String subtitle) {
        Intent intent = new Intent(context, ReminderReceiver.class);
        intent.putExtra(EXTRA_TYPE, type);
        intent.putExtra(EXTRA_ITEM_ID, id);
        intent.putExtra(EXTRA_TITLE, title);
        intent.putExtra(EXTRA_SUBTITLE, subtitle);
        return PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
    }
}
