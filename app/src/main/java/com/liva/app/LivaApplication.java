package com.liva.app;

import android.app.Application;

import com.liva.app.notification.NotificationHelper;

/**
 * Application entry point for Liva. Initializes local notification channels.
 */
public class LivaApplication extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        NotificationHelper.ensureChannel(this);
    }
}
