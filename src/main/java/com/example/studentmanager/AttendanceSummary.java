package com.example.studentmanager;

public record AttendanceSummary(
    String studentCode,
    String studentName,
    String subjectName,
    int totalSessions,
    int presentCount,
    int absentCount,
    int lateCount
) {
    public double attendanceRate() {
        return totalSessions == 0 ? 0 : (presentCount + lateCount) * 100.0 / totalSessions;
    }
}
