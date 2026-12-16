package com.smartlibrary.model;

import com.smartlibrary.util.DateText;

/** One line of the admin "Transactions" table. */
public class AdminTransaction {
    private long id;
    private String memberName;     // null if the member was removed
    private String memberEmail;
    private String studentId;
    private String bookTitle;      // null if the book was deleted
    private String borrowedAt;
    private String returnedAt;
    private String status;

    public long getId() { return id; }
    public void setId(long v) { this.id = v; }
    public String getMemberName() { return memberName == null ? "Removed member" : memberName; }
    public void setMemberName(String v) { this.memberName = v; }
    public String getMemberEmail() { return memberEmail; }
    public void setMemberEmail(String v) { this.memberEmail = v; }
    public String getStudentId() { return studentId; }
    public void setStudentId(String v) { this.studentId = v; }
    public String getBookTitle() { return bookTitle == null ? "Deleted book" : bookTitle; }
    public void setBookTitle(String v) { this.bookTitle = v; }
    public String getBorrowedAt() { return borrowedAt; }
    public void setBorrowedAt(String v) { this.borrowedAt = v; }
    public String getReturnedAt() { return returnedAt; }
    public void setReturnedAt(String v) { this.returnedAt = v; }
    public String getStatus() { return status; }
    public void setStatus(String v) { this.status = v; }

    public String getBorrowedDateTime() { return DateText.dateTime(borrowedAt); }
    public String getReturnedDateTime() { return DateText.dateTime(returnedAt); }

    public boolean isActive() { return "borrowed".equals(status); }
}
