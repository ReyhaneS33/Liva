package com.liva.app.model;

public class ManagedFileItem {
    public long id;
    public String displayName;
    public String mimeType;
    public String fileCategory; // docs, images, media, other
    public long sizeBytes;
    public String localPath;
    public String sourceUri;
    public long addedAt;

    public ManagedFileItem() {
        this.displayName = "";
        this.mimeType = "application/octet-stream";
        this.fileCategory = "other";
        this.localPath = "";
        this.sourceUri = "";
    }
}
