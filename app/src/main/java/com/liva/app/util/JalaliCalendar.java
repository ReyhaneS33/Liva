package com.liva.app.util;

/**
 * Pure mathematical converter between Gregorian and Solar Hijri (Jalali) dates.
 * Used to render authentic Persian calendar dates and grids offline with zero external libraries.
 */
public final class JalaliCalendar {

    private static final String[] PERSIAN_MONTHS = {
            "فروردین", "اردیبهشت", "خرداد",
            "تیر", "مرداد", "شهریور",
            "مهر", "آبان", "آذر",
            "دی", "بهمن", "اسفند"
    };

    private static final int[] G_DAYS_IN_MONTH = {
            31, 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31
    };

    private static final int[] J_DAYS_IN_MONTH = {
            31, 31, 31, 31, 31, 31, 30, 30, 30, 30, 30, 29
    };

    private JalaliCalendar() {
    }

    public static final class YearMonthDay {
        public final int year;
        public final int month; // 1..12
        public final int day;   // 1..31

        public YearMonthDay(int year, int month, int day) {
            this.year = year;
            this.month = month;
            this.day = day;
        }
    }

    /**
     * Converts a Gregorian date (year, month 1..12, day 1..31) to a Jalali date.
     */
    public static YearMonthDay gregorianToJalali(int gy, int gm, int gd) {
        int gy2 = (gm > 2) ? (gy + 1) : gy;
        int[] g_d_m = {0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334};
        int days = 355666 + (365 * gy)
                + ((gy2 + 3) / 4)
                - ((gy2 + 99) / 100)
                + ((gy2 + 399) / 400)
                + gd + g_d_m[gm - 1];

        int jy = -1595 + (33 * (days / 12053));
        days %= 12053;
        jy += 4 * (days / 1461);
        days %= 1461;
        if (days > 365) {
            jy += (days - 1) / 365;
            days = (days - 1) % 365;
        }
        int jm;
        int jd;
        if (days < 186) {
            jm = 1 + (days / 31);
            jd = 1 + (days % 31);
        } else {
            jm = 7 + ((days - 186) / 30);
            jd = 1 + ((days - 186) % 30);
        }
        return new YearMonthDay(jy, jm, jd);
    }

    /**
     * Converts a Jalali date (year, month 1..12, day 1..31) to a Gregorian date.
     */
    public static YearMonthDay jalaliToGregorian(int jy, int jm, int jd) {
        int jyAdj = jy + 1595;
        int days = -355668 + (365 * jyAdj) + ((jyAdj / 33) * 8) + (((jyAdj % 33) + 3) / 4) + jd
                + ((jm < 7) ? (jm - 1) * 31 : ((jm - 7) * 30) + 186);

        int gy = 400 * (days / 146097);
        days %= 146097;
        if (days > 36524) {
            gy += 100 * (--days / 36524);
            days %= 36524;
            if (days >= 365) {
                days++;
            }
        }
        gy += 4 * (days / 1461);
        days %= 1461;
        if (days > 365) {
            gy += (days - 1) / 365;
            days = (days - 1) % 365;
        }
        int gd = days + 1;
        boolean leap = ((gy % 4 == 0) && (gy % 100 != 0)) || (gy % 400 == 0);
        int[] sal_a = {0, 31, leap ? 29 : 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31};
        int gm = 1;
        while (gm <= 12 && gd > sal_a[gm]) {
            gd -= sal_a[gm];
            gm++;
        }
        return new YearMonthDay(gy, gm, gd);
    }

    public static boolean isJalaliLeapYear(int jy) {
        YearMonthDay g1 = jalaliToGregorian(jy, 12, 30);
        YearMonthDay back = gregorianToJalali(g1.year, g1.month, g1.day);
        return back.year == jy && back.month == 12 && back.day == 30;
    }

    public static int getDaysInJalaliMonth(int jy, int jm) {
        if (jm < 1 || jm > 12) {
            return 30;
        }
        if (jm == 12) {
            return isJalaliLeapYear(jy) ? 30 : 29;
        }
        return J_DAYS_IN_MONTH[jm - 1];
    }

    public static int getDaysInGregorianMonth(int gy, int gm) {
        if (gm == 2) {
            boolean leap = ((gy % 4 == 0) && (gy % 100 != 0)) || (gy % 400 == 0);
            return leap ? 29 : 28;
        }
        return G_DAYS_IN_MONTH[gm - 1];
    }

    public static String getPersianMonthName(int jm) {
        if (jm < 1 || jm > 12) {
            return "";
        }
        return PERSIAN_MONTHS[jm - 1];
    }
}
