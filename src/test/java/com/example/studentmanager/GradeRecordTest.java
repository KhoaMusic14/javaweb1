package com.example.studentmanager;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GradeRecordTest {
    @Test
    void calculatesWeightedAverageAndClassificationUsingConfiguredScale() {
        GradeRecord grade = new GradeRecord(1, "SV1", "Sinh viên", 1, "MH1", "Môn học",
            "2026-HK1", 10, 8, 7);

        assertEquals(7.6, grade.average(), 0.001);
        assertEquals("Khá", grade.classification());
    }

    @Test
    void classifiesAtConfiguredBoundaries() {
        assertEquals("Giỏi", gradeWithFinalScore(8.5).classification());
        assertEquals("Khá", gradeWithFinalScore(7).classification());
        assertEquals("Đạt", gradeWithFinalScore(5).classification());
        assertEquals("Chưa đạt", gradeWithFinalScore(4.99).classification());
    }

    private GradeRecord gradeWithFinalScore(double score) {
        return new GradeRecord(1, "SV1", "Sinh viên", 1, "MH1", "Môn học",
            "2026-HK1", score, score, score);
    }
}
