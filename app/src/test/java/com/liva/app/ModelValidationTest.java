package com.liva.app;

import com.liva.app.model.CalendarEvent;
import com.liva.app.model.NoteItem;
import com.liva.app.model.TaskItem;
import com.liva.app.model.UserProfile;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class ModelValidationTest {

    @Test
    public void testTaskAndEventValidation() {
        TaskItem task = new TaskItem();
        assertFalse(task.isValid());
        task.title = "Finish project report";
        assertTrue(task.isValid());

        CalendarEvent ev = new CalendarEvent();
        ev.title = "Team Sync";
        ev.eventDate = "2026-12-01";
        assertTrue(ev.isValid());
    }

    @Test
    public void testNoteContentAndProfileInitials() {
        NoteItem note = new NoteItem();
        assertFalse(note.hasAnyContent());
        note.content = "Shopping list";
        assertTrue(note.hasAnyContent());

        UserProfile profile = new UserProfile();
        assertEquals("L", profile.getInitials("Liva"));

        profile.fullName = "Sara Ahmadi";
        assertEquals("SA", profile.getInitials("Liva"));

        profile.fullName = "ریحانه صادقی";
        assertEquals("رص", profile.getInitials("لیوا"));
    }
}
