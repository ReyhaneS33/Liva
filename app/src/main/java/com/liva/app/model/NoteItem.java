package com.liva.app.model;

public class NoteItem {
    public long id;
    public String title;
    public String content;
    public int colorIndex; // 0..5
    public boolean pinned;
    public long createdAt;
    public long updatedAt;

    public NoteItem() {
        this.title = "";
        this.content = "";
        this.colorIndex = 0;
    }

    public boolean hasAnyContent() {
        boolean hasTitle = title != null && !title.trim().isEmpty();
        boolean hasBody = content != null && !content.trim().isEmpty();
        return hasTitle || hasBody;
    }
}
