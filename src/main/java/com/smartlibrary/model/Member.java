package com.smartlibrary.model;

/** A student as shown in the admin "Members" table. */
public class Member {
    private long id;
    private String name;
    private String email;
    private String phone;
    private String college;
    private String branch;
    private String studentId;
    private String year;
    private String section;
    private int activeLoans;
    private int activeWaits;

    public long getId() { return id; }
    public void setId(long v) { this.id = v; }
    public String getName() { return name; }
    public void setName(String v) { this.name = v; }
    public String getEmail() { return email; }
    public void setEmail(String v) { this.email = v; }
    public String getPhone() { return phone; }
    public void setPhone(String v) { this.phone = v; }
    public String getCollege() { return college; }
    public void setCollege(String v) { this.college = v; }
    public String getBranch() { return branch; }
    public void setBranch(String v) { this.branch = v; }
    public String getStudentId() { return studentId; }
    public void setStudentId(String v) { this.studentId = v; }
    public String getYear() { return year; }
    public void setYear(String v) { this.year = v; }
    public String getSection() { return section; }
    public void setSection(String v) { this.section = v; }
    public int getActiveLoans() { return activeLoans; }
    public void setActiveLoans(int v) { this.activeLoans = v; }
    public int getActiveWaits() { return activeWaits; }
    public void setActiveWaits(int v) { this.activeWaits = v; }

    public String getInitials() { return Initials.of(name); }
}
