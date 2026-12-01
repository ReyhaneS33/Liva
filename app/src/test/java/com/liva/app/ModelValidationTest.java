package com.liva.app;

import com.liva.app.model.CalendarEvent;
import com.liva.app.model.CourseClassItem;
import com.liva.app.model.CourseFileItem;
import com.liva.app.model.TaskItem;
import com.liva.app.model.UserProfile;
import com.liva.app.util.LocaleHelper;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class ModelValidationTest {

    @Test
    public void testTaskTypesAndValidation() {
        TaskItem task = new TaskItem();
        assertFalse(task.isValid());
        assertEquals(TaskItem.TYPE_DAILY, task.taskType);

        task.title = "Prepare Algorithms Homework";
        task.taskType = TaskItem.TYPE_ASSIGNMENT;
        assertTrue(task.isValid());

        int dailyColor = LocaleHelper.getTaskTypeColorRes(TaskItem.TYPE_DAILY);
        int assignColor = LocaleHelper.getTaskTypeColorRes(TaskItem.TYPE_ASSIGNMENT);
        int examColor = LocaleHelper.getTaskTypeColorRes(TaskItem.TYPE_EXAM);
        assertNotEquals(dailyColor, assignColor);
        assertNotEquals(dailyColor, examColor);
        assertNotEquals(assignColor, examColor);

        CalendarEvent ev = new CalendarEvent();
        ev.title = "Study Group";
        ev.eventDate = "2026-12-01";
        assertTrue(ev.isValid());
    }

    @Test
    public void testWeeklyCourseClassAndDirectPvLinks() {
        CourseClassItem cls = new CourseClassItem();
        assertFalse(cls.isValid());

        cls.courseName = "  ساختمان   داده‌ها ";
        cls.dayOfWeek = 0; // Saturday
        cls.professorName = "دکتر کریمی";
        cls.startTime = "08:00";
        cls.endTime = "10:00";
        cls.building = "دانشکده مهندسی";
        cls.roomNumber = "304";
        cls.professorId = "@dr_karimi";
        cls.channelLink = "https://t.me/+AbCdEfGh123";

        assertTrue(cls.isValid());
        assertEquals("ساختمان داده‌ها", CourseFileItem.normalizeCourseKey(cls.courseName));

        // Direct PV resolution for @username, bare username, t.me, Bale/Eitaa
        assertEquals("dr_karimi", CourseClassItem.extractTelegramUsername("@dr_karimi"));
        assertEquals("dr_karimi", CourseClassItem.extractTelegramUsername("dr_karimi"));
        assertEquals("dr_karimi", CourseClassItem.extractTelegramUsername("https://t.me/dr_karimi"));
        assertNull(CourseClassItem.extractTelegramUsername("https://ble.ir/dr_karimi"));
        assertEquals("AbCdEfGh123", CourseClassItem.extractTelegramInviteHash("https://t.me/+AbCdEfGh123"));
        assertEquals("https://t.me/dr_karimi", CourseClassItem.resolveDirectUrl("@dr_karimi"));
        assertEquals("https://t.me/dr_karimi", CourseClassItem.resolveDirectUrl("dr_karimi"));
        assertEquals("https://ble.ir/dr_karimi", CourseClassItem.resolveDirectUrl("ble.ir/dr_karimi"));

        CourseFileItem fileItem = new CourseFileItem();
        assertFalse(fileItem.isValid());
        fileItem.courseKey = CourseFileItem.normalizeCourseKey(cls.courseName);
        fileItem.displayName = "جلسه-اول.pdf";
        assertTrue(fileItem.isValid());
    }

    @Test
    public void testAcademicProfileInitials() {
        UserProfile profile = new UserProfile();
        assertEquals("L", profile.getInitials("Liva"));

        profile.fullName = "Sara Ahmadi";
        profile.major = "Computer Engineering";
        profile.degreeKey = "bachelor";
        assertEquals("SA", profile.getInitials("Liva"));
        assertEquals("Computer Engineering", profile.major);
        assertEquals("bachelor", profile.degreeKey);

        profile.fullName = "ریحانه صادقی";
        assertEquals("رص", profile.getInitials("لیوا"));
    }
}
