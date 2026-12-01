package com.liva.app.ui;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.Window;
import android.view.WindowInsetsController;

import com.liva.app.R;
import com.liva.app.data.UserPreferences;
import com.liva.app.util.LocaleHelper;

/**
 * Base Activity applying Liva's English/Persian locale, full RTL/LTR layout direction,
 * and Light/Dark theme configuration across all screens.
 */
public abstract class BaseActivity extends Activity {

    protected static final int REQ_NOTIFICATION_PERMISSION = 501;

    private String appliedLang;
    private String appliedTheme;

    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(LocaleHelper.applyConfiguration(newBase));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        UserPreferences prefs = new UserPreferences(this);
        appliedLang = prefs.getLanguage();
        appliedTheme = prefs.getTheme();

        super.onCreate(savedInstanceState);
        configureWindowAppearance();
    }

    @Override
    protected void onResume() {
        super.onResume();
        UserPreferences prefs = new UserPreferences(this);
        String currentLang = prefs.getLanguage();
        String currentTheme = prefs.getTheme();
        if (!currentLang.equals(appliedLang) || !currentTheme.equals(appliedTheme)) {
            appliedLang = currentLang;
            appliedTheme = currentTheme;
            recreateSmoothly();
        }
    }

    @SuppressWarnings("deprecation")
    protected void configureWindowAppearance() {
        Window window = getWindow();
        if (window == null) {
            return;
        }
        boolean persian = LocaleHelper.isPersian(this);
        boolean dark = LocaleHelper.isDarkActive(this);

        View decor = window.getDecorView();
        decor.setLayoutDirection(persian ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);

        window.setStatusBarColor(getColor(R.color.liva_background));
        window.setNavigationBarColor(getColor(R.color.liva_surface));

        if (Build.VERSION.SDK_INT >= 30) {
            WindowInsetsController controller = window.getInsetsController();
            if (controller != null) {
                int mask = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                        | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
                controller.setSystemBarsAppearance(dark ? 0 : mask, mask);
            }
        } else {
            int flags = decor.getSystemUiVisibility();
            if (!dark) {
                flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
                if (Build.VERSION.SDK_INT >= 27) {
                    flags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
                }
            } else {
                flags &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
                if (Build.VERSION.SDK_INT >= 27) {
                    flags &= ~View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
                }
            }
            decor.setSystemUiVisibility(flags);
        }
    }

    @SuppressWarnings("deprecation")
    public void recreateSmoothly() {
        recreate();
        overridePendingTransition(R.anim.fade_slide_in, R.anim.fade_out);
    }

    public void requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= 33) {
            if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(
                        new String[]{Manifest.permission.POST_NOTIFICATIONS},
                        REQ_NOTIFICATION_PERMISSION
                );
            }
        }
    }
}
