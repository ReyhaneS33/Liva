package com.liva.app.notification;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import com.liva.app.R;
import com.liva.app.ui.MainActivity;
import com.liva.app.util.LocaleHelper;

/**
 * Standard Android notification channel and notification builder for Liva.
 */
public final class NotificationHelper {

    public static final String CHANNEL_ID = "liva_reminders_channel";

    private NotificationHelper() {
    }

    public static void ensureChannel(Context context) {
        Context localized = LocaleHelper.applyConfiguration(context);
        NotificationManager nm = context.getSystemService(NotificationManager.class);
        if (nm == null) {
            return;
        }
        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID,
                localized.getString(R.string.notif_channel_name),
                NotificationManager.IMPORTANCE_HIGH
        );
        channel.setDescription(localized.getString(R.string.notif_channel_desc));
        channel.enableVibration(true);
        nm.createNotificationChannel(channel);
    }

    public static boolean hasNotificationPermission(Context context) {
        if (Build.VERSION.SDK_INT >= 33) {
            return context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                    == PackageManager.PERMISSION_GRANTED;
        }
        return true;
    }

    public static void showReminderNotification(
            Context context,
            int notificationId,
            String title,
            String body,
            int targetTabIndex) {

        if (!hasNotificationPermission(context)) {
            return;
        }
        ensureChannel(context);

        NotificationManager nm = context.getSystemService(NotificationManager.class);
        if (nm == null) {
            return;
        }

        Intent openIntent = new Intent(context, MainActivity.class);
        openIntent.putExtra(MainActivity.EXTRA_INITIAL_TAB, targetTabIndex);
        openIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);

        PendingIntent pendingIntent = PendingIntent.getActivity(
                context,
                notificationId,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        Notification notification = new Notification.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(new Notification.BigTextStyle().bigText(body))
                .setColor(context.getColor(R.color.liva_primary))
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .build();

        nm.notify(notificationId, notification);
    }
}
