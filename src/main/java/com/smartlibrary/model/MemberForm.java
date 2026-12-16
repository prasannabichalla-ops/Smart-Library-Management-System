package com.smartlibrary.model;

/** Values typed into the registration form (and the admin "Add member" form). */
public class MemberForm {
    private String name = "";
    private String email = "";
    private String phone = "";
    private String college = "";
    private String branch = "";
    private String studentId = "";
    private String year = "";
    private String section = "";
    private String password = "";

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
    public String getPassword() { return password; }
    public void setPassword(String v) { this.password = v; }
}
