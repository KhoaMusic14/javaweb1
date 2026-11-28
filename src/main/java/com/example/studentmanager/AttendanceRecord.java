package com.example.studentmanager;

public record AttendanceRecord(
    int studentId,
    String studentCode,
    String studentName,
    int subjectId,
    String subjectName,
    String attendanceDate,
    String status,
    String note
) {
}
