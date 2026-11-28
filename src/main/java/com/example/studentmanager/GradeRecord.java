package com.example.studentmanager;

public record GradeRecord(
    int studentId,
    String studentCode,
    String studentName,
    int subjectId,
    String subjectCode,
    String subjectName,
    String term,
    double attendanceScore,
    double midtermScore,
    double finalScore
) {
    public double average() {
        return attendanceScore * 0.1 + midtermScore * 0.3 + finalScore * 0.6;
    }

    public String classification() {
        double score = average();
        if (score >= 8.5) return "Giỏi";
        if (score >= 7) return "Khá";
        if (score >= 5) return "Đạt";
        return "Chưa đạt";
    }
}
