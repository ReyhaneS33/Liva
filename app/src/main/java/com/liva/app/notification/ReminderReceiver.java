package com.liva.app.notification;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import com.liva.app.R;
import com.liva.app.data.UserPreferences;
import com.liva.app.ui.MainActivity;
import com.liva.app.util.LocaleHelper;

/**
 * Receives scheduled task and calendar event alarms and posts standard Android notifications.
 */
public class ReminderReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (context == null || intent == null) {
            return;
        }
        UserPreferences prefs = new UserPreferences(context);
        if (!prefs.areNotificationsEnabled()) {
            return;
        }

        String type = intent.getStringExtra(ReminderScheduler.EXTRA_TYPE);
        long itemId = intent.getLongExtra(ReminderScheduler.EXTRA_ITEM_ID, 0L);
        String rawTitle = intent.getStringExtra(ReminderScheduler.EXTRA_TITLE);
        String rawSubtitle = intent.getStringExtra(ReminderScheduler.EXTRA_SUBTITLE);

        Context localized = LocaleHelper.applyConfiguration(context);
        boolean isTask = ReminderScheduler.TYPE_TASK.equals(type);
        if (isTask && !prefs.areTaskRemindersEnabled()) {
            return;
        }
        if (!isTask && !prefs.areEventRemindersEnabled()) {
            return;
        }

        String prefix = localized.getString(isTask ? R.string.notif_task_prefix : R.string.notif_event_prefix);
        String title = (rawTitle == null || rawTitle.isEmpty()) ? prefix : (prefix + ": " + rawTitle);
        String body = (rawSubtitle == null || rawSubtitle.isEmpty())
                ? localized.getString(R.string.app_tagline)
                : rawSubtitle;

        int notifId = (isTask ? 10_000 : 20_000) + (int) (itemId % 9_000);
        int targetTab = isTask ? MainActivity.TAB_TASKS : MainActivity.TAB_CALENDAR;

        NotificationHelper.showReminderNotification(context, notifId, title, body, targetTab);
    }
}
