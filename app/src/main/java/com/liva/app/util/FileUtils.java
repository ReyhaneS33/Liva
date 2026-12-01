package com.liva.app.util;

import android.content.Context;

import java.util.Locale;

/**
 * File size formatting, MIME category classification, and filename sanitization helpers.
 */
public final class FileUtils {

    public static final String CAT_DOCS = "docs";
    public static final String CAT_IMAGES = "images";
    public static final String CAT_MEDIA = "media";
    public static final String CAT_OTHER = "other";

    private FileUtils() {
    }

    public static String formatFileSize(long bytes, boolean persian) {
        if (bytes < 0) {
            bytes = 0;
        }
        String formatted;
        if (bytes < 1024) {
            formatted = bytes + (persian ? " بایت" : " B");
        } else if (bytes < 1024L * 1024L) {
            formatted = String.format(Locale.US, "%.1f", bytes / 1024.0) + (persian ? " کیلوبایت" : " KB");
        } else if (bytes < 1024L * 1024L * 1024L) {
            formatted = String.format(Locale.US, "%.1f", bytes / (1024.0 * 1024.0)) + (persian ? " مگابایت" : " MB");
        } else {
            formatted = String.format(Locale.US, "%.2f", bytes / (1024.0 * 1024.0 * 1024.0)) + (persian ? " گیگابایت" : " GB");
        }
        return LocaleHelper.localizeDigits(formatted, persian);
    }

    public static String formatFileSize(Context context, long bytes) {
        return formatFileSize(bytes, LocaleHelper.isPersian(context));
    }

    public static String classifyFile(String mimeType, String fileName) {
        String mime = mimeType == null ? "" : mimeType.toLowerCase(Locale.US);
        String name = fileName == null ? "" : fileName.toLowerCase(Locale.US);

        if (mime.startsWith("image/") || endsWithAny(name, ".png", ".jpg", ".jpeg", ".webp", ".gif", ".bmp")) {
            return CAT_IMAGES;
        }
        if (mime.startsWith("audio/") || mime.startsWith("video/")
                || endsWithAny(name, ".mp3", ".wav", ".ogg", ".m4a", ".mp4", ".mkv", ".webm")) {
            return CAT_MEDIA;
        }
        if (mime.startsWith("text/")
                || mime.contains("pdf")
                || mime.contains("word")
                || mime.contains("sheet")
                || mime.contains("presentation")
                || mime.contains("json")
                || mime.contains("xml")
                || endsWithAny(name, ".pdf", ".txt", ".md", ".doc", ".docx", ".xls", ".xlsx", ".ppt", ".pptx", ".csv", ".json", ".xml")) {
            return CAT_DOCS;
        }
        return CAT_OTHER;
    }

    public static boolean isTextPreviewable(String mimeType, String fileName) {
        String mime = mimeType == null ? "" : mimeType.toLowerCase(Locale.US);
        String name = fileName == null ? "" : fileName.toLowerCase(Locale.US);
        return mime.startsWith("text/")
                || mime.contains("json")
                || mime.contains("xml")
                || endsWithAny(name, ".txt", ".md", ".csv", ".json", ".xml", ".log", ".ini", ".yaml", ".yml");
    }

    public static boolean isImagePreviewable(String mimeType, String fileName) {
        return CAT_IMAGES.equals(classifyFile(mimeType, fileName));
    }

    public static String sanitizeFileName(String rawName) {
        if (rawName == null || rawName.trim().isEmpty()) {
            return "file_" + System.currentTimeMillis();
        }
        String cleaned = rawName.replaceAll("[\\\\/:*?\"<>|\\x00-\\x1F]", "_").trim();
        if (cleaned.isEmpty() || ".".equals(cleaned) || "..".equals(cleaned)) {
            return "file_" + System.currentTimeMillis();
        }
        return cleaned;
    }

    public static int countWords(String text) {
        if (text == null) {
            return 0;
        }
        String trimmed = text.trim();
        if (trimmed.isEmpty()) {
            return 0;
        }
        return trimmed.split("\\s+").length;
    }

    private static boolean endsWithAny(String text, String... suffixes) {
        for (String s : suffixes) {
            if (text.endsWith(s)) {
                return true;
            }
        }
        return false;
    }
}
