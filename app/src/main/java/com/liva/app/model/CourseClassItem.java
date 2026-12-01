package com.liva.app.model;

/**
 * Represents a university class entry in Liva's Weekly Class Schedule.
 */
public class CourseClassItem {
    public long id;
    public String courseName;
    public int dayOfWeek;        // 0 = Saturday (شنبه) .. 6 = Friday (جمعه)
    public String professorName;
    public String startTime;     // HH:mm
    public String endTime;       // HH:mm
    public String building;
    public String roomNumber;
    public String professorId;
    public String channelLink;
    public int colorIndex;       // 0..5
    public long createdAt;

    public CourseClassItem() {
        this.courseName = "";
        this.dayOfWeek = 0;
        this.professorName = "";
        this.startTime = "08:00";
        this.endTime = "10:00";
        this.building = "";
        this.roomNumber = "";
        this.professorId = "";
        this.channelLink = "";
        this.colorIndex = 0;
    }

    public boolean isValid() {
        return courseName != null && !courseName.trim().isEmpty();
    }
}
