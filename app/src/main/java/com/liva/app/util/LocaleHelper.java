package com.liva.app.util;

import android.content.Context;
import android.content.res.Configuration;
import android.content.res.Resources;

import com.liva.app.R;
import com.liva.app.data.UserPreferences;
import com.liva.app.model.TaskItem;

import java.util.Locale;

/**
 * Centralizes English/Persian locale application, RTL/LTR layout direction,
 * Light/Dark UI mode configuration override, and localized labels.
 */
public final class LocaleHelper {

    public static final String LANG_EN = "en";
    public static final String LANG_FA = "fa";

    public static final String THEME_LIGHT = "light";
    public static final String THEME_DARK = "dark";

    private static final char[] PERSIAN_DIGITS = {
            '۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹'
    };

    private LocaleHelper() {
    }

    public static Context applyConfiguration(Context base) {
        UserPreferences prefs = new UserPreferences(base);
        String lang = prefs.getLanguage();
        String theme = prefs.getTheme();

        Locale locale = new Locale(lang);
        Locale.setDefault(locale);

        Resources res = base.getResources();
        Configuration config = new Configuration(res.getConfiguration());
        config.setLocale(locale);
        config.setLayoutDirection(locale);

        int nightMaskClear = config.uiMode & ~Configuration.UI_MODE_NIGHT_MASK;
        if (THEME_DARK.equals(theme)) {
            config.uiMode = nightMaskClear | Configuration.UI_MODE_NIGHT_YES;
        } else {
            config.uiMode = nightMaskClear | Configuration.UI_MODE_NIGHT_NO;
        }

        return base.createConfigurationContext(config);
    }

    public static boolean isPersian(Context context) {
        return LANG_FA.equals(new UserPreferences(context).getLanguage());
    }

    public static boolean isDarkActive(Context context) {
        int nightMode = context.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK;
        return nightMode == Configuration.UI_MODE_NIGHT_YES;
    }

    public static String localizeDigits(String input, boolean persian) {
        if (input == null || !persian) {
            return input == null ? "" : input;
        }
        StringBuilder sb = new StringBuilder(input.length());
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            if (c >= '0' && c <= '9') {
                sb.append(PERSIAN_DIGITS[c - '0']);
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    public static String formatNumber(Context context, long number) {
        return localizeDigits(String.valueOf(number), isPersian(context));
    }

    public static String getTaskTypeLabel(Context context, String taskType) {
        if (TaskItem.TYPE_ASSIGNMENT.equals(taskType)) {
            return context.getString(R.string.task_type_assignment);
        } else if (TaskItem.TYPE_EXAM.equals(taskType)) {
            return context.getString(R.string.task_type_exam);
        } else {
            return context.getString(R.string.task_type_daily);
        }
    }

    public static int getTaskTypeColorRes(String taskType) {
        if (TaskItem.TYPE_ASSIGNMENT.equals(taskType)) {
            return R.color.task_type_assignment;
        } else if (TaskItem.TYPE_EXAM.equals(taskType)) {
            return R.color.task_type_exam;
        } else {
            return R.color.task_type_daily;
        }
    }

    public static String getCategoryLabel(Context context, String categoryKey) {
        if (categoryKey == null) {
            return context.getString(R.string.cat_personal);
        }
        switch (categoryKey) {
            case "work":
                return context.getString(R.string.cat_work);
            case "study":
                return context.getString(R.string.cat_study);
            case "health":
                return context.getString(R.string.cat_health);
            case "shopping":
                return context.getString(R.string.cat_shopping);
            case "finance":
                return context.getString(R.string.cat_finance);
            case "personal":
            default:
                return context.getString(R.string.cat_personal);
        }
    }

    public static int getCategoryColorRes(String categoryKey) {
        if (categoryKey == null) {
            return R.color.cat_personal;
        }
        switch (categoryKey) {
            case "work":
                return R.color.cat_work;
            case "study":
                return R.color.cat_study;
            case "health":
                return R.color.cat_health;
            case "shopping":
                return R.color.cat_shopping;
            case "finance":
                return R.color.cat_finance;
            case "personal":
            default:
                return R.color.cat_personal;
        }
    }

    public static String getPriorityShortLabel(Context context, int priority) {
        if (priority >= 3) {
            return context.getString(R.string.priority_short_high);
        } else if (priority == 2) {
            return context.getString(R.string.priority_short_medium);
        } else {
            return context.getString(R.string.priority_short_low);
        }
    }

    public static String getDegreeLabel(Context context, String degreeKey) {
        if (degreeKey == null || degreeKey.isEmpty()) {
            return "";
        }
        switch (degreeKey) {
            case "associate":
                return context.getString(R.string.degree_associate);
            case "bachelor":
                return context.getString(R.string.degree_bachelor);
            case "master":
                return context.getString(R.string.degree_master);
            case "phd":
                return context.getString(R.string.degree_phd);
            case "prof_doc":
                return context.getString(R.string.degree_prof_doc);
            default:
                return "";
        }
    }

    public static String getClassDayLabel(Context context, int dayIndex) {
        switch (dayIndex) {
            case 0:
                return context.getString(R.string.day_sat);
            case 1:
                return context.getString(R.string.day_sun);
            case 2:
                return context.getString(R.string.day_mon);
            case 3:
                return context.getString(R.string.day_tue);
            case 4:
                return context.getString(R.string.day_wed);
            case 5:
                return context.getString(R.string.day_thu);
            case 6:
            default:
                return context.getString(R.string.day_fri);
        }
    }
}
