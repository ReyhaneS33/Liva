package com.liva.app.model;

/**
 * Represents a course folder entry in the Files tab, ordered by Weekly Schedule occurrence.
 */
public class CourseFolderSummary {
    public long primaryClassId;
    public String courseKey;
    public String courseName;
    public String professorName;
    public String scheduleSummary;
    public int colorIndex;
    public int fileCount;

    public CourseFolderSummary() {
        this.courseKey = "";
        this.courseName = "";
        this.professorName = "";
        this.scheduleSummary = "";
    }
}
