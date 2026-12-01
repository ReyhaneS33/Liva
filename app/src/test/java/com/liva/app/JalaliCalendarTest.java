package com.liva.app;

import com.liva.app.util.JalaliCalendar;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class JalaliCalendarTest {

    @Test
    public void testGregorianToJalaliKnownDates() {
        // 2026-12-01 == 1405-09-10 (10 Azar 1405)
        JalaliCalendar.YearMonthDay j1 = JalaliCalendar.gregorianToJalali(2026, 12, 1);
        assertEquals(1405, j1.year);
        assertEquals(9, j1.month);
        assertEquals(10, j1.day);
        assertEquals("آذر", JalaliCalendar.getPersianMonthName(j1.month));

        // 2026-03-21 == 1405-01-01 (1 Farvardin 1405)
        JalaliCalendar.YearMonthDay j2 = JalaliCalendar.gregorianToJalali(2026, 3, 21);
        assertEquals(1405, j2.year);
        assertEquals(1, j2.month);
        assertEquals(1, j2.day);
    }

    @Test
    public void testRoundTripAcrossYears() {
        int[][] dates = {
                {2024, 2, 29},
                {2025, 3, 20},
                {2025, 3, 21},
                {2026, 1, 1},
                {2026, 12, 1},
                {2027, 8, 15},
                {2030, 12, 31}
        };
        for (int[] g : dates) {
            JalaliCalendar.YearMonthDay j = JalaliCalendar.gregorianToJalali(g[0], g[1], g[2]);
            JalaliCalendar.YearMonthDay back = JalaliCalendar.jalaliToGregorian(j.year, j.month, j.day);
            assertEquals(g[0], back.year);
            assertEquals(g[1], back.month);
            assertEquals(g[2], back.day);
        }
    }

    @Test
    public void testJalaliLeapYearAndMonthLengths() {
        // 1403 is a Jalali leap year (30 days in Esfand), 1404 and 1405 are normal (29 days)
        assertTrue(JalaliCalendar.isJalaliLeapYear(1403));
        assertFalse(JalaliCalendar.isJalaliLeapYear(1404));
        assertFalse(JalaliCalendar.isJalaliLeapYear(1405));

        assertEquals(31, JalaliCalendar.getDaysInJalaliMonth(1405, 1));
        assertEquals(31, JalaliCalendar.getDaysInJalaliMonth(1405, 6));
        assertEquals(30, JalaliCalendar.getDaysInJalaliMonth(1405, 7));
        assertEquals(30, JalaliCalendar.getDaysInJalaliMonth(1403, 12));
        assertEquals(29, JalaliCalendar.getDaysInJalaliMonth(1405, 12));
    }
}
