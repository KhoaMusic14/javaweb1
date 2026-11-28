package com.example.studentmanager;

public record TuitionPayment(
    String studentCode,
    String studentName,
    String term,
    long amount,
    String paidAt,
    String note
) {
}
