package com.smartlibrary.model;

import com.smartlibrary.util.DateText;

/** A book a student currently has (or had) - used on "My Books", history and dashboards. */
public class LoanRow {
    private long transactionId;
    private long bookId;
    private String title;
    private String author;
    private String category;
    private String borrowedAt;
    private String returnedAt;
    private String status;     // "borrowed" or "returned"

    public long getTransactionId() { return transactionId; }
    public void setTransactionId(long v) { this.transactionId = v; }
    public long getBookId() { return bookId; }
    public void setBookId(long v) { this.bookId = v; }
    public String getTitle() { return title; }
    public void setTitle(String v) { this.title = v; }
    public String getAuthor() { return author; }
    public void setAuthor(String v) { this.author = v; }
    public String getCategory() { return category; }
    public void setCategory(String v) { this.category = v; }
    public String getBorrowedAt() { return borrowedAt; }
    public void setBorrowedAt(String v) { this.borrowedAt = v; }
    public String getReturnedAt() { return returnedAt; }
    public void setReturnedAt(String v) { this.returnedAt = v; }
    public String getStatus() { return status; }
    public void setStatus(String v) { this.status = v; }

    public String getBorrowedDate() { return DateText.date(borrowedAt); }
    public String getReturnedDate() { return DateText.date(returnedAt); }

    public boolean isActive() { return "borrowed".equals(status); }

    public int getTone() {
        String c = category == null ? "" : category.trim().toLowerCase();
        return Math.abs(c.hashCode() % 6);
    }
}
