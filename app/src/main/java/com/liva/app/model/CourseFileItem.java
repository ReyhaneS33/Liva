package com.liva.app.model;

import java.util.Locale;

/**
 * Represents an imported file or photo belonging to a university course in Liva.
 */
public class CourseFileItem {
    public long id;
    public long classId;
    public String courseKey;    // Normalized course key linking same-named course sessions
    public String displayName;
    public String storedPath;
    public String mimeType;
    public String category;     // images, docs, media, other
    public long sizeBytes;
    public long createdAt;

    public CourseFileItem() {
        this.courseKey = "";
        this.displayName = "";
        this.storedPath = "";
        this.mimeType = "application/octet-stream";
        this.category = "other";
    }

    public static String normalizeCourseKey(String courseName) {
        if (courseName == null) {
            return "";
        }
        return courseName.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }

    public boolean isValid() {
        return displayName != null && !displayName.trim().isEmpty()
                && courseKey != null && !courseKey.trim().isEmpty();
    }
}
