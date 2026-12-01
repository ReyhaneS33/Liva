package com.liva.app.util;

import android.content.Context;

import com.liva.app.R;
import com.liva.app.data.UserPreferences;

import java.util.Calendar;
import java.util.Locale;

/**
 * Canonical ISO date/time utilities with localized Gregorian (English) and Jalali (Persian) rendering.
 */
public final class DateTimeUtils {

    private static final String[] EN_MONTHS_SHORT = {
            "Jan", "Feb", "Mar", "Apr", "May", "Jun",
            "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    };

    private static final String[] EN_MONTHS_FULL = {
            "January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December"
    };

    private static final String[] EN_WEEKDAYS = {
            "", "Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday"
    };

    private static final String[] FA_WEEKDAYS = {
            "", "یکشنبه", "دوشنبه", "سه‌شنبه", "چهارشنبه", "پنج‌شنبه", "جمعه", "شنبه"
    };

    private DateTimeUtils() {
    }

    public static String todayIso() {
        Calendar cal = Calendar.getInstance();
        return toIsoDate(
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH) + 1,
                cal.get(Calendar.DAY_OF_MONTH)
        );
    }

    public static String toIsoDate(int year, int month1Based, int day) {
        return String.format(Locale.US, "%04d-%02d-%02d", year, month1Based, day);
    }

    public static String toTime24(int hour, int minute) {
        return String.format(Locale.US, "%02d:%02d", hour, minute);
    }

    public static int[] parseIsoDate(String isoDate) {
        if (isoDate == null || isoDate.length() < 10) {
            Calendar c = Calendar.getInstance();
            return new int[]{c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH)};
        }
        try {
            String[] parts = isoDate.trim().split("-");
            return new int[]{
                    Integer.parseInt(parts[0]),
                    Integer.parseInt(parts[1]),
                    Integer.parseInt(parts[2])
            };
        } catch (Exception e) {
            Calendar c = Calendar.getInstance();
            return new int[]{c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH)};
        }
    }

    public static int[] parseTime(String hhmm) {
        if (hhmm == null || !hhmm.contains(":")) {
            return new int[]{9, 0};
        }
        try {
            String[] p = hhmm.trim().split(":");
            return new int[]{Integer.parseInt(p[0]), Integer.parseInt(p[1])};
        } catch (Exception e) {
            return new int[]{9, 0};
        }
    }

    public static long computeEpochMillis(String isoDate, String hhmm) {
        int[] ymd = parseIsoDate(isoDate);
        int[] hm = (hhmm == null || hhmm.trim().isEmpty()) ? new int[]{9, 0} : parseTime(hhmm);
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.YEAR, ymd[0]);
        cal.set(Calendar.MONTH, ymd[1] - 1);
        cal.set(Calendar.DAY_OF_MONTH, ymd[2]);
        cal.set(Calendar.HOUR_OF_DAY, hm[0]);
        cal.set(Calendar.MINUTE, hm[1]);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTimeInMillis();
    }

    public static int getDayOfWeek(int gy, int gm, int gd) {
        Calendar cal = Calendar.getInstance();
        cal.set(gy, gm - 1, gd, 12, 0, 0);
        return cal.get(Calendar.DAY_OF_WEEK); // 1=Sun .. 7=Sat
    }

    public static String formatFullDate(Context context, String isoDate) {
        boolean persian = LocaleHelper.isPersian(context);
        return formatFullDateForLang(isoDate, persian);
    }

    public static String formatFullDateForLang(String isoDate, boolean persian) {
        int[] ymd = parseIsoDate(isoDate);
        int dow = getDayOfWeek(ymd[0], ymd[1], ymd[2]);
        if (persian) {
            JalaliCalendar.YearMonthDay j = JalaliCalendar.gregorianToJalali(ymd[0], ymd[1], ymd[2]);
            String raw = FA_WEEKDAYS[dow] + "، " + j.day + " " + JalaliCalendar.getPersianMonthName(j.month) + " " + j.year;
            return LocaleHelper.localizeDigits(raw, true);
        } else {
            return EN_WEEKDAYS[dow] + ", " + EN_MONTHS_SHORT[ymd[1] - 1] + " " + ymd[2] + ", " + ymd[0];
        }
    }

    public static String formatShortDate(Context context, String isoDate) {
        if (isoDate == null || isoDate.isEmpty()) {
            return "";
        }
        boolean persian = LocaleHelper.isPersian(context);
        int[] ymd = parseIsoDate(isoDate);
        if (persian) {
            JalaliCalendar.YearMonthDay j = JalaliCalendar.gregorianToJalali(ymd[0], ymd[1], ymd[2]);
            return LocaleHelper.localizeDigits(j.day + " " + JalaliCalendar.getPersianMonthName(j.month), true);
        } else {
            return EN_MONTHS_SHORT[ymd[1] - 1] + " " + ymd[2];
        }
    }

    public static String formatSecondaryCalendarHint(Context context, String isoDate) {
        boolean persian = LocaleHelper.isPersian(context);
        int[] ymd = parseIsoDate(isoDate);
        if (persian) {
            return EN_MONTHS_SHORT[ymd[1] - 1] + " " + ymd[2] + ", " + ymd[0];
        } else {
            JalaliCalendar.YearMonthDay j = JalaliCalendar.gregorianToJalali(ymd[0], ymd[1], ymd[2]);
            return j.year + "/" + String.format(Locale.US, "%02d/%02d", j.month, j.day) + " Shamsi";
        }
    }

    public static String formatMonthYearTitle(int year, int month1Based, boolean persian) {
        if (persian) {
            return LocaleHelper.localizeDigits(
                    JalaliCalendar.getPersianMonthName(month1Based) + " " + year,
                    true
            );
        } else {
            return EN_MONTHS_FULL[month1Based - 1] + " " + year;
        }
    }

    public static String formatTime(Context context, String hhmm) {
        if (hhmm == null || hhmm.trim().isEmpty()) {
            return "";
        }
        boolean persian = LocaleHelper.isPersian(context);
        boolean use24h = new UserPreferences(context).isUse24HourFormat();
        int[] hm = parseTime(hhmm);
        int h = hm[0];
        int m = hm[1];
        if (use24h) {
            return LocaleHelper.localizeDigits(String.format(Locale.US, "%02d:%02d", h, m), persian);
        } else {
            String suffix = persian ? (h < 12 ? " ق.ظ" : " ب.ظ") : (h < 12 ? " AM" : " PM");
            int h12 = h % 12;
            if (h12 == 0) {
                h12 = 12;
            }
            return LocaleHelper.localizeDigits(String.format(Locale.US, "%d:%02d", h12, m), persian) + suffix;
        }
    }

    public static String formatTimestampDateTime(Context context, long epochMillis) {
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(epochMillis);
        String iso = toIsoDate(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH));
        String time = toTime24(cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE));
        return formatShortDate(context, iso) + " • " + formatTime(context, time);
    }

    public static int getGreetingStringRes(int hourOfDay) {
        if (hourOfDay >= 5 && hourOfDay < 12) {
            return R.string.greeting_morning;
        } else if (hourOfDay >= 12 && hourOfDay < 17) {
            return R.string.greeting_afternoon;
        } else {
            return R.string.greeting_evening;
        }
    }
}
