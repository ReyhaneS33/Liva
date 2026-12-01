package com.liva.app.model;

public class CalendarEvent {
    public long id;
    public String title;
    public String description;
    public String location;
    public String eventDate;      // YYYY-MM-DD
    public String startTime;      // HH:mm
    public String endTime;        // HH:mm
    public long triggerMillis;
    public int reminderMinutes;   // -1 = none, 0 = at start, 10, 30, 60
    public int colorIndex;        // 0..5
    public long createdAt;

    public CalendarEvent() {
        this.title = "";
        this.description = "";
        this.location = "";
        this.eventDate = "";
        this.startTime = "09:00";
        this.endTime = "10:00";
        this.reminderMinutes = 10;
        this.colorIndex = 0;
    }

    public boolean isValid() {
        return title != null && !title.trim().isEmpty()
                && eventDate != null && !eventDate.trim().isEmpty();
    }
}
