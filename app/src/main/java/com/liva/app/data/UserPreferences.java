package com.liva.app.data;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;

import com.liva.app.model.UserProfile;
import com.liva.app.util.LocaleHelper;

import java.util.Locale;

/**
 * Stores local user preferences, settings, and personal profile offline using SharedPreferences.
 */
public class UserPreferences {

    private static final String PREFS_NAME = "liva_local_preferences";

    private static final String KEY_LANGUAGE = "pref_language";
    private static final String KEY_THEME = "pref_theme";
    private static final String KEY_NOTIFICATIONS = "pref_notifications_enabled";
    private static final String KEY_TASK_REMINDERS = "pref_task_reminders";
    private static final String KEY_EVENT_REMINDERS = "pref_event_reminders";
    private static final String KEY_USE_24H = "pref_use_24h";
    private static final String KEY_CONFIRM_DELETE = "pref_confirm_delete";
    private static final String KEY_FIRST_DAY = "pref_first_day_of_week";
    private static final String KEY_SEEDED = "pref_seeded_starter_v2";

    private static final String KEY_PROF_NAME = "profile_full_name";
    private static final String KEY_PROF_MAJOR = "profile_major";
    private static final String KEY_PROF_DEGREE = "profile_degree";
    private static final String KEY_PROF_EMAIL = "profile_email";
    private static final String KEY_PROF_AVATAR_COLOR = "profile_avatar_color";

    private final Context appContext;
    private final SharedPreferences prefs;

    public UserPreferences(Context context) {
        this.appContext = context.getApplicationContext();
        this.prefs = this.appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public String getLanguage() {
        String saved = prefs.getString(KEY_LANGUAGE, null);
        if (saved != null && !saved.isEmpty()) {
            return saved;
        }
        String sysLang = Locale.getDefault().getLanguage();
        if ("fa".equalsIgnoreCase(sysLang)) {
            return LocaleHelper.LANG_FA;
        }
        return LocaleHelper.LANG_EN;
    }

    public void setLanguage(String lang) {
        prefs.edit().putString(KEY_LANGUAGE, lang).apply();
    }

    /**
     * Always returns either THEME_LIGHT or THEME_DARK (no System Default option).
     */
    public String getTheme() {
        String saved = prefs.getString(KEY_THEME, null);
        if (LocaleHelper.THEME_DARK.equals(saved)) {
            return LocaleHelper.THEME_DARK;
        }
        if (LocaleHelper.THEME_LIGHT.equals(saved)) {
            return LocaleHelper.THEME_LIGHT;
        }
        int sysNight = appContext.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK;
        return (sysNight == Configuration.UI_MODE_NIGHT_YES)
                ? LocaleHelper.THEME_DARK
                : LocaleHelper.THEME_LIGHT;
    }

    public void setTheme(String theme) {
        String valid = LocaleHelper.THEME_DARK.equals(theme)
                ? LocaleHelper.THEME_DARK
                : LocaleHelper.THEME_LIGHT;
        prefs.edit().putString(KEY_THEME, valid).apply();
    }

    public boolean areNotificationsEnabled() {
        return prefs.getBoolean(KEY_NOTIFICATIONS, true);
    }

    public void setNotificationsEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_NOTIFICATIONS, enabled).apply();
    }

    public boolean areTaskRemindersEnabled() {
        return prefs.getBoolean(KEY_TASK_REMINDERS, true);
    }

    public void setTaskRemindersEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_TASK_REMINDERS, enabled).apply();
    }

    public boolean areEventRemindersEnabled() {
        return prefs.getBoolean(KEY_EVENT_REMINDERS, true);
    }

    public void setEventRemindersEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_EVENT_REMINDERS, enabled).apply();
    }

    public boolean isUse24HourFormat() {
        return prefs.getBoolean(KEY_USE_24H, true);
    }

    public void setUse24HourFormat(boolean use24h) {
        prefs.edit().putBoolean(KEY_USE_24H, use24h).apply();
    }

    public boolean isConfirmDeleteEnabled() {
        return prefs.getBoolean(KEY_CONFIRM_DELETE, true);
    }

    public void setConfirmDeleteEnabled(boolean confirm) {
        prefs.edit().putBoolean(KEY_CONFIRM_DELETE, confirm).apply();
    }

    public String getFirstDayOfWeekSetting() {
        return prefs.getString(KEY_FIRST_DAY, "auto");
    }

    public void setFirstDayOfWeekSetting(String value) {
        prefs.edit().putString(KEY_FIRST_DAY, value).apply();
    }

    public int getResolvedFirstDayOfWeek(boolean isPersian) {
        String setting = getFirstDayOfWeekSetting();
        if ("sat".equals(setting)) {
            return 7;
        } else if ("sun".equals(setting)) {
            return 1;
        } else if ("mon".equals(setting)) {
            return 2;
        }
        return isPersian ? 7 : 1;
    }

    public boolean isStarterDataSeeded() {
        return prefs.getBoolean(KEY_SEEDED, false)
                || prefs.getBoolean("pref_seeded_starter_v1", false);
    }

    public void setStarterDataSeeded(boolean seeded) {
        prefs.edit().putBoolean(KEY_SEEDED, seeded).apply();
    }

    public UserProfile getUserProfile() {
        UserProfile p = new UserProfile();
        p.fullName = prefs.getString(KEY_PROF_NAME, "");
        p.major = prefs.getString(KEY_PROF_MAJOR, "");
        p.degreeKey = prefs.getString(KEY_PROF_DEGREE, "");
        p.email = prefs.getString(KEY_PROF_EMAIL, "");
        p.avatarColorIndex = prefs.getInt(KEY_PROF_AVATAR_COLOR, 0);
        return p;
    }

    public void saveUserProfile(UserProfile p) {
        prefs.edit()
                .putString(KEY_PROF_NAME, p.fullName == null ? "" : p.fullName.trim())
                .putString(KEY_PROF_MAJOR, p.major == null ? "" : p.major.trim())
                .putString(KEY_PROF_DEGREE, p.degreeKey == null ? "" : p.degreeKey.trim())
                .putString(KEY_PROF_EMAIL, p.email == null ? "" : p.email.trim())
                .putInt(KEY_PROF_AVATAR_COLOR, p.avatarColorIndex)
                .apply();
    }

    public void resetProfileData() {
        prefs.edit()
                .remove(KEY_PROF_NAME)
                .remove(KEY_PROF_MAJOR)
                .remove(KEY_PROF_DEGREE)
                .remove(KEY_PROF_EMAIL)
                .remove(KEY_PROF_AVATAR_COLOR)
                .apply();
    }
}
