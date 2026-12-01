package com.liva.app;

import com.liva.app.util.DateTimeUtils;
import com.liva.app.util.LocaleHelper;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class DateTimeUtilsTest {

    @Test
    public void testIsoFormattingAndParsing() {
        String iso = DateTimeUtils.toIsoDate(2026, 12, 1);
        assertEquals("2026-12-01", iso);

        int[] parsed = DateTimeUtils.parseIsoDate(iso);
        assertEquals(2026, parsed[0]);
        assertEquals(12, parsed[1]);
        assertEquals(1, parsed[2]);
    }

    @Test
    public void testBilingualFullDateFormatting() {
        String en = DateTimeUtils.formatFullDateForLang("2026-12-01", false);
        assertEquals("Tuesday, Dec 1, 2026", en);

        String fa = DateTimeUtils.formatFullDateForLang("2026-12-01", true);
        assertTrue(fa.contains("۱۰"));
        assertTrue(fa.contains("آذر"));
        assertTrue(fa.contains("۱۴۰۵"));
    }

    @Test
    public void testDigitLocalization() {
        assertEquals("۱۴۰۵/۰۹/۱۰", LocaleHelper.localizeDigits("1405/09/10", true));
        assertEquals("1405/09/10", LocaleHelper.localizeDigits("1405/09/10", false));
    }
}
