package com.liva.app.data;

import android.content.Context;
import android.content.SharedPreferences;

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
    private static final String KEY_SEEDED = "pref_seeded_starter_v1";

    private static final String KEY_PROF_NAME = "profile_full_name";
    private static final String KEY_PROF_ROLE = "profile_role_title";
    private static final String KEY_PROF_EMAIL = "profile_email";
    private static final String KEY_PROF_PHONE = "profile_phone";
    private static final String KEY_PROF_BIO = "profile_bio";
    private static final String KEY_PROF_GOAL = "profile_daily_goal";
    private static final String KEY_PROF_AVATAR_COLOR = "profile_avatar_color";

    private final SharedPreferences prefs;

    public UserPreferences(Context context) {
        this.prefs = context.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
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

    public String getTheme() {
        return prefs.getString(KEY_THEME, LocaleHelper.THEME_SYSTEM);
    }

    public void setTheme(String theme) {
        prefs.edit().putString(KEY_THEME, theme).apply();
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

    /**
     * Returns "auto", "sat", "sun", or "mon".
     */
    public String getFirstDayOfWeekSetting() {
        return prefs.getString(KEY_FIRST_DAY, "auto");
    }

    public void setFirstDayOfWeekSetting(String value) {
        prefs.edit().putString(KEY_FIRST_DAY, value).apply();
    }

    /**
     * Resolves Calendar.SATURDAY (7), Calendar.SUNDAY (1), or Calendar.MONDAY (2).
     */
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
        return prefs.getBoolean(KEY_SEEDED, false);
    }

    public void setStarterDataSeeded(boolean seeded) {
        prefs.edit().putBoolean(KEY_SEEDED, seeded).apply();
    }

    public UserProfile getUserProfile() {
        UserProfile p = new UserProfile();
        p.fullName = prefs.getString(KEY_PROF_NAME, "");
        p.roleTitle = prefs.getString(KEY_PROF_ROLE, "");
        p.email = prefs.getString(KEY_PROF_EMAIL, "");
        p.phone = prefs.getString(KEY_PROF_PHONE, "");
        p.bio = prefs.getString(KEY_PROF_BIO, "");
        p.dailyTaskGoal = prefs.getInt(KEY_PROF_GOAL, 5);
        p.avatarColorIndex = prefs.getInt(KEY_PROF_AVATAR_COLOR, 0);
        return p;
    }

    public void saveUserProfile(UserProfile p) {
        int safeGoal = Math.max(1, Math.min(50, p.dailyTaskGoal));
        prefs.edit()
                .putString(KEY_PROF_NAME, p.fullName == null ? "" : p.fullName.trim())
                .putString(KEY_PROF_ROLE, p.roleTitle == null ? "" : p.roleTitle.trim())
                .putString(KEY_PROF_EMAIL, p.email == null ? "" : p.email.trim())
                .putString(KEY_PROF_PHONE, p.phone == null ? "" : p.phone.trim())
                .putString(KEY_PROF_BIO, p.bio == null ? "" : p.bio.trim())
                .putInt(KEY_PROF_GOAL, safeGoal)
                .putInt(KEY_PROF_AVATAR_COLOR, p.avatarColorIndex)
                .apply();
    }

    public void resetProfileData() {
        prefs.edit()
                .remove(KEY_PROF_NAME)
                .remove(KEY_PROF_ROLE)
                .remove(KEY_PROF_EMAIL)
                .remove(KEY_PROF_PHONE)
                .remove(KEY_PROF_BIO)
                .remove(KEY_PROF_GOAL)
                .remove(KEY_PROF_AVATAR_COLOR)
                .apply();
    }
}
