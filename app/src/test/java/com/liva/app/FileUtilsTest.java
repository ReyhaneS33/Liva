package com.liva.app;

import com.liva.app.util.FileUtils;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class FileUtilsTest {

    @Test
    public void testFileClassification() {
        assertEquals(FileUtils.CAT_IMAGES, FileUtils.classifyFile("image/jpeg", "photo.jpg"));
        assertEquals(FileUtils.CAT_DOCS, FileUtils.classifyFile("application/pdf", "report.pdf"));
        assertEquals(FileUtils.CAT_MEDIA, FileUtils.classifyFile("audio/mpeg", "voice.mp3"));
        assertEquals(FileUtils.CAT_OTHER, FileUtils.classifyFile("application/zip", "archive.zip"));
    }

    @Test
    public void testFileSizeFormatting() {
        assertEquals("512 B", FileUtils.formatFileSize(512, false));
        assertEquals("2.0 KB", FileUtils.formatFileSize(2048, false));
        assertTrue(FileUtils.formatFileSize(1024 * 1024, true).contains("مگابایت"));
    }

    @Test
    public void testSanitizeAndWordCount() {
        String safe = FileUtils.sanitizeFileName("../my:secret*note?.txt");
        assertFalse(safe.contains("/"));
        assertFalse(safe.contains("*"));
        assertFalse(safe.contains("?"));

        assertEquals(0, FileUtils.countWords("   "));
        assertEquals(4, FileUtils.countWords("Organize your daily tasks"));
        assertEquals(4, FileUtils.countWords("برنامه مدیریت کارهای روزانه"));
    }
}
