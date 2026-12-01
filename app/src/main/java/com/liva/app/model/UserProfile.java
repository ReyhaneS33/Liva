package com.liva.app.model;

public class UserProfile {
    public String fullName;
    public String major;      // Field of study (رشته تحصیلی)
    public String degreeKey;  // Academic degree (مقطع تحصیلی): "", associate, bachelor, master, phd, prof_doc
    public String email;
    public int avatarColorIndex; // 0..5

    public UserProfile() {
        this.fullName = "";
        this.major = "";
        this.degreeKey = "";
        this.email = "";
        this.avatarColorIndex = 0;
    }

    public String getInitials(String fallback) {
        String source = (fullName == null || fullName.trim().isEmpty()) ? fallback : fullName.trim();
        if (source == null || source.trim().isEmpty()) {
            return "L";
        }
        String[] parts = source.trim().split("\\s+");
        if (parts.length >= 2 && !parts[0].isEmpty() && !parts[1].isEmpty()) {
            return (String.valueOf(parts[0].charAt(0)) + parts[1].charAt(0)).toUpperCase();
        }
        return String.valueOf(source.charAt(0)).toUpperCase();
    }
}
