package com.liva.app.model;

import java.util.Locale;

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

    /**
     * Extracts a direct Telegram username/domain if the input is @username, a bare username,
     * or a t.me/username / telegram.me/username URL (excluding invite hashes).
     */
    public static String extractTelegramUsername(String raw) {
        if (raw == null) {
            return null;
        }
        String s = raw.trim();
        if (s.isEmpty()) {
            return null;
        }
        if (s.startsWith("@")) {
            String u = s.substring(1).trim();
            return isPlausibleUsername(u) ? u : null;
        }
        String lower = s.toLowerCase(Locale.ROOT);
        String[] prefixes = {
                "https://t.me/", "http://t.me/", "t.me/",
                "https://telegram.me/", "http://telegram.me/", "telegram.me/"
        };
        for (String p : prefixes) {
            if (lower.startsWith(p)) {
                String rest = s.substring(p.length());
                int qIdx = rest.indexOf('?');
                if (qIdx >= 0) {
                    rest = rest.substring(0, qIdx);
                }
                int slashIdx = rest.indexOf('/');
                if (slashIdx >= 0) {
                    rest = rest.substring(0, slashIdx);
                }
                if (rest.startsWith("+") || "joinchat".equalsIgnoreCase(rest)) {
                    return null;
                }
                return isPlausibleUsername(rest) ? rest : null;
            }
        }
        // Plain username without scheme, slash, or dot (e.g. "dr_karimi")
        if (!s.contains("/") && !s.contains(".") && !s.contains(":") && isPlausibleUsername(s)) {
            return s;
        }
        return null;
    }

    /**
     * Extracts a Telegram invite hash if the link is t.me/+HASH or t.me/joinchat/HASH.
     */
    public static String extractTelegramInviteHash(String raw) {
        if (raw == null) {
            return null;
        }
        String s = raw.trim();
        String lower = s.toLowerCase(Locale.ROOT);
        String[] prefixes = {
                "https://t.me/", "http://t.me/", "t.me/",
                "https://telegram.me/", "http://telegram.me/", "telegram.me/"
        };
        for (String p : prefixes) {
            if (lower.startsWith(p)) {
                String rest = s.substring(p.length()).trim();
                int qIdx = rest.indexOf('?');
                if (qIdx >= 0) {
                    rest = rest.substring(0, qIdx);
                }
                if (rest.startsWith("+") && rest.length() > 1) {
                    return rest.substring(1);
                }
                if (rest.toLowerCase(Locale.ROOT).startsWith("joinchat/") && rest.length() > 9) {
                    return rest.substring(9);
                }
            }
        }
        return null;
    }

    /**
     * Resolves any professor ID (@username, bare username, or full messenger URL such as
     * Telegram, Bale, Eitaa, Rubika, WhatsApp) into a valid https:// or scheme URI.
     */
    public static String resolveDirectUrl(String raw) {
        if (raw == null) {
            return "";
        }
        String s = raw.trim();
        if (s.isEmpty()) {
            return "";
        }
        String lower = s.toLowerCase(Locale.ROOT);
        if (lower.startsWith("http://")
                || lower.startsWith("https://")
                || lower.startsWith("tg://")
                || lower.startsWith("mailto:")) {
            return s;
        }
        if (s.startsWith("@")) {
            return "https://t.me/" + s.substring(1).trim();
        }
        if (s.contains("/") || s.contains(".")) {
            return "https://" + s;
        }
        return "https://t.me/" + s;
    }

    private static boolean isPlausibleUsername(String candidate) {
        if (candidate == null || candidate.length() < 3) {
            return false;
        }
        for (int i = 0; i < candidate.length(); i++) {
            char c = candidate.charAt(i);
            boolean ok = (c >= 'a' && c <= 'z')
                    || (c >= 'A' && c <= 'Z')
                    || (c >= '0' && c <= '9')
                    || c == '_';
            if (!ok) {
                return false;
            }
        }
        return true;
    }
}
