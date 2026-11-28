package com.example.studentmanager;

public class Student {
    private Integer id;
    private String studentCode;
    private String fullName;
    private String dateOfBirth;
    private String gender;
    private String email;
    private String major;
    private double gpa;
    private String address;
    private String phone;
    private String avatarPath;
    private String faculty;
    private Integer classId;
    private String cohort;
    private String className;

    public Student() {
    }

    public Student(Integer id, String studentCode, String fullName, String dateOfBirth,
                   String gender, String email, String major, double gpa) {
        this.id = id;
        this.studentCode = studentCode;
        this.fullName = fullName;
        this.dateOfBirth = dateOfBirth;
        this.gender = gender;
        this.email = email;
        this.major = major;
        this.gpa = gpa;
    }

    public Student(Integer id, String studentCode, String fullName, String dateOfBirth,
                   String gender, String email, String major, double gpa, String address,
                   String phone, String avatarPath, String faculty, Integer classId, String cohort) {
        this(id, studentCode, fullName, dateOfBirth, gender, email, major, gpa);
        this.address = address;
        this.phone = phone;
        this.avatarPath = avatarPath;
        this.faculty = faculty;
        this.classId = classId;
        this.cohort = cohort;
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getStudentCode() { return studentCode; }
    public void setStudentCode(String studentCode) { this.studentCode = studentCode; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getDateOfBirth() { return dateOfBirth; }
    public void setDateOfBirth(String dateOfBirth) { this.dateOfBirth = dateOfBirth; }
    public String getGender() { return gender; }
    public void setGender(String gender) { this.gender = gender; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getMajor() { return major; }
    public void setMajor(String major) { this.major = major; }
    public double getGpa() { return gpa; }
    public void setGpa(double gpa) { this.gpa = gpa; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getAvatarPath() { return avatarPath; }
    public void setAvatarPath(String avatarPath) { this.avatarPath = avatarPath; }
    public String getFaculty() { return faculty; }
    public void setFaculty(String faculty) { this.faculty = faculty; }
    public Integer getClassId() { return classId; }
    public void setClassId(Integer classId) { this.classId = classId; }
    public String getCohort() { return cohort; }
    public void setCohort(String cohort) { this.cohort = cohort; }
    public String getClassName() { return className; }
    public void setClassName(String className) { this.className = className; }
}
