package com.liva.app.model;

public class UserProfile {
    public String fullName;
    public String roleTitle;
    public String email;
    public String phone;
    public String bio;
    public int dailyTaskGoal;
    public int avatarColorIndex; // 0..5

    public UserProfile() {
        this.fullName = "";
        this.roleTitle = "";
        this.email = "";
        this.phone = "";
        this.bio = "";
        this.dailyTaskGoal = 5;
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
