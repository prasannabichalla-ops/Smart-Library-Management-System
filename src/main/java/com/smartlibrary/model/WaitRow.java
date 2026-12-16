package com.smartlibrary.model;

import com.smartlibrary.util.DateText;

/** A waiting-list entry shown to a student. */
public class WaitRow {
    private long id;
    private long bookId;
    private String title;
    private String author;
    private String category;
    private String createdAt;
    private String status;     // waiting, ready, fulfilled, cancelled
    private int position;      // 1 = first in line (only meaningful when waiting)

    public long getId() { return id; }
    public void setId(long v) { this.id = v; }
    public long getBookId() { return bookId; }
    public void setBookId(long v) { this.bookId = v; }
    public String getTitle() { return title; }
    public void setTitle(String v) { this.title = v; }
    public String getAuthor() { return author; }
    public void setAuthor(String v) { this.author = v; }
    public String getCategory() { return category; }
    public void setCategory(String v) { this.category = v; }
    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String v) { this.createdAt = v; }
    public String getStatus() { return status; }
    public void setStatus(String v) { this.status = v; }
    public int getPosition() { return position; }
    public void setPosition(int v) { this.position = v; }

    public String getCreatedDate() { return DateText.date(createdAt); }

    public boolean isWaiting() { return "waiting".equals(status); }
    public boolean isReady() { return "ready".equals(status); }

    public int getTone() {
        String c = category == null ? "" : category.trim().toLowerCase();
        return Math.abs(c.hashCode() % 6);
    }
}
