package com.example.studentmanager;

public record TuitionSummary(
    int studentId,
    String studentCode,
    String studentName,
    String term,
    int credits,
    long totalAmount,
    long paidAmount
) {
    public long remainingAmount() {
        return Math.max(totalAmount - paidAmount, 0);
    }
}
