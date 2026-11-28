package com.example.studentmanager;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Repository
public class AcademicOperationsDao {
    private final long tuitionPerCredit;
    private final String databaseUrl;

    public AcademicOperationsDao(
        @Value("${student-manager.database-url:jdbc:sqlite:students.db}") String databaseUrl,
        @Value("${student-manager.tuition-per-credit:360000}") long tuitionPerCredit
    ) {
        this.databaseUrl = databaseUrl;
        this.tuitionPerCredit = tuitionPerCredit;
        initialize();
    }

    private void initialize() {
        try (Connection connection = connect(); Statement statement = connection.createStatement()) {
            statement.execute("""
                CREATE TABLE IF NOT EXISTS course_registrations (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    student_id INTEGER NOT NULL,
                    subject_id INTEGER NOT NULL,
                    term TEXT NOT NULL,
                    UNIQUE(student_id, subject_id, term)
                )
                """);
            statement.execute("""
                CREATE TABLE IF NOT EXISTS grade_records (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    student_id INTEGER NOT NULL,
                    subject_id INTEGER NOT NULL,
                    term TEXT NOT NULL,
                    attendance_score REAL NOT NULL,
                    midterm_score REAL NOT NULL,
                    final_score REAL NOT NULL,
                    UNIQUE(student_id, subject_id, term)
                )
                """);
            statement.execute("""
                CREATE TABLE IF NOT EXISTS attendance_records (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    student_id INTEGER NOT NULL,
                    subject_id INTEGER NOT NULL,
                    attendance_date TEXT NOT NULL,
                    status TEXT NOT NULL CHECK(status IN ('PRESENT', 'ABSENT', 'LATE')),
                    note TEXT,
                    UNIQUE(student_id, subject_id, attendance_date)
                )
                """);
            statement.execute("""
                CREATE TABLE IF NOT EXISTS tuition_payments (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    student_id INTEGER NOT NULL,
                    term TEXT NOT NULL,
                    amount INTEGER NOT NULL CHECK(amount > 0),
                    paid_at TEXT NOT NULL,
                    note TEXT
                )
                """);
        } catch (SQLException exception) {
            throw new IllegalStateException("Không thể khởi tạo dữ liệu học tập, điểm danh và học phí", exception);
        }
    }

    public List<GradeRecord> findGrades() {
        String sql = """
            SELECT g.student_id, s.student_code, s.full_name, g.subject_id, sub.code AS subject_code,
                   sub.name AS subject_name, g.term, g.attendance_score, g.midterm_score, g.final_score
            FROM grade_records g
            JOIN students s ON s.id=g.student_id
            JOIN subjects sub ON sub.id=g.subject_id
            ORDER BY g.term DESC, s.student_code, sub.code
            """;
        List<GradeRecord> grades = new ArrayList<>();
        try (Connection connection = connect();
             Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(sql)) {
            while (result.next()) {
                grades.add(new GradeRecord(
                    result.getInt("student_id"), result.getString("student_code"),
                    result.getString("full_name"), result.getInt("subject_id"),
                    result.getString("subject_code"), result.getString("subject_name"),
                    result.getString("term"), result.getDouble("attendance_score"),
                    result.getDouble("midterm_score"), result.getDouble("final_score")
                ));
            }
            return grades;
        } catch (SQLException exception) {
            throw new IllegalStateException("Không thể tải bảng điểm", exception);
        }
    }

    public List<GradeRecord> findGradesForStudent(int studentId) {
        return findGrades().stream().filter(grade -> grade.studentId() == studentId).toList();
    }

    public void saveGrade(int studentId, int subjectId, String term,
                          double attendanceScore, double midtermScore, double finalScore) {
        String registrationSql = """
            INSERT INTO course_registrations(student_id, subject_id, term) VALUES (?, ?, ?)
            ON CONFLICT(student_id, subject_id, term) DO NOTHING
            """;
        String gradeSql = """
            INSERT INTO grade_records(student_id, subject_id, term, attendance_score, midterm_score, final_score)
            VALUES (?, ?, ?, ?, ?, ?)
            ON CONFLICT(student_id, subject_id, term) DO UPDATE SET
                attendance_score=excluded.attendance_score,
                midterm_score=excluded.midterm_score,
                final_score=excluded.final_score
            """;
        try (Connection connection = connect()) {
            connection.setAutoCommit(false);
            try (PreparedStatement registration = connection.prepareStatement(registrationSql);
                 PreparedStatement grade = connection.prepareStatement(gradeSql)) {
                ensureStudentAndSubjectExist(connection, studentId, subjectId);
                registration.setInt(1, studentId);
                registration.setInt(2, subjectId);
                registration.setString(3, term.trim());
                registration.executeUpdate();
                grade.setInt(1, studentId);
                grade.setInt(2, subjectId);
                grade.setString(3, term.trim());
                grade.setDouble(4, attendanceScore);
                grade.setDouble(5, midtermScore);
                grade.setDouble(6, finalScore);
                grade.executeUpdate();
                connection.commit();
            } catch (SQLException exception) {
                connection.rollback();
                throw exception;
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Không thể lưu điểm học phần", exception);
        }
    }

    public void registerCourse(int studentId, int subjectId, String term) {
        String sql = """
            INSERT INTO course_registrations(student_id, subject_id, term)
            VALUES (?, ?, ?)
            ON CONFLICT(student_id, subject_id, term) DO NOTHING
            """;
        try (Connection connection = connect(); PreparedStatement statement = connection.prepareStatement(sql)) {
            ensureStudentAndSubjectExist(connection, studentId, subjectId);
            statement.setInt(1, studentId);
            statement.setInt(2, subjectId);
            statement.setString(3, term.trim());
            statement.executeUpdate();
        } catch (SQLException exception) {
            throw new IllegalStateException("Không thể đăng ký học phần", exception);
        }
    }

    public void deleteGrade(int studentId, int subjectId, String term) {
        String sql = "DELETE FROM grade_records WHERE student_id=? AND subject_id=? AND term=?";
        try (Connection connection = connect(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, studentId);
            statement.setInt(2, subjectId);
            statement.setString(3, term);
            statement.executeUpdate();
        } catch (SQLException exception) {
            throw new IllegalStateException("Không thể xóa kết quả học phần", exception);
        }
    }

    public List<AttendanceRecord> findAttendance() {
        String sql = """
            SELECT a.student_id, s.student_code, s.full_name, a.subject_id,
                   sub.name AS subject_name, a.attendance_date, a.status, a.note
            FROM attendance_records a
            JOIN students s ON s.id=a.student_id
            JOIN subjects sub ON sub.id=a.subject_id
            ORDER BY a.attendance_date DESC, s.student_code
            """;
        List<AttendanceRecord> records = new ArrayList<>();
        try (Connection connection = connect();
             Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(sql)) {
            while (result.next()) {
                records.add(new AttendanceRecord(
                    result.getInt("student_id"), result.getString("student_code"),
                    result.getString("full_name"), result.getInt("subject_id"),
                    result.getString("subject_name"), result.getString("attendance_date"),
                    result.getString("status"), result.getString("note")
                ));
            }
            return records;
        } catch (SQLException exception) {
            throw new IllegalStateException("Không thể tải dữ liệu điểm danh", exception);
        }
    }

    public List<AttendanceSummary> findAttendanceSummaries() {
        String sql = """
            SELECT s.student_code, s.full_name, sub.name AS subject_name, COUNT(*) AS total_sessions,
                   SUM(CASE WHEN a.status='PRESENT' THEN 1 ELSE 0 END) AS present_count,
                   SUM(CASE WHEN a.status='ABSENT' THEN 1 ELSE 0 END) AS absent_count,
                   SUM(CASE WHEN a.status='LATE' THEN 1 ELSE 0 END) AS late_count
            FROM attendance_records a
            JOIN students s ON s.id=a.student_id
            JOIN subjects sub ON sub.id=a.subject_id
            GROUP BY a.student_id, a.subject_id
            ORDER BY s.student_code, sub.name
            """;
        List<AttendanceSummary> summaries = new ArrayList<>();
        try (Connection connection = connect();
             Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(sql)) {
            while (result.next()) {
                summaries.add(new AttendanceSummary(
                    result.getString("student_code"), result.getString("full_name"),
                    result.getString("subject_name"), result.getInt("total_sessions"),
                    result.getInt("present_count"), result.getInt("absent_count"),
                    result.getInt("late_count")
                ));
            }
            return summaries;
        } catch (SQLException exception) {
            throw new IllegalStateException("Không thể tổng hợp tỷ lệ chuyên cần", exception);
        }
    }

    public List<AttendanceSummary> findAttendanceSummariesForStudent(int studentId) {
        String sql = """
            SELECT s.student_code, s.full_name, sub.name AS subject_name, COUNT(*) AS total_sessions,
                   SUM(CASE WHEN a.status='PRESENT' THEN 1 ELSE 0 END) AS present_count,
                   SUM(CASE WHEN a.status='ABSENT' THEN 1 ELSE 0 END) AS absent_count,
                   SUM(CASE WHEN a.status='LATE' THEN 1 ELSE 0 END) AS late_count
            FROM attendance_records a
            JOIN students s ON s.id=a.student_id
            JOIN subjects sub ON sub.id=a.subject_id
            WHERE a.student_id=?
            GROUP BY a.student_id, a.subject_id
            ORDER BY sub.name
            """;
        List<AttendanceSummary> summaries = new ArrayList<>();
        try (Connection connection = connect(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, studentId);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    summaries.add(new AttendanceSummary(
                        result.getString("student_code"), result.getString("full_name"),
                        result.getString("subject_name"), result.getInt("total_sessions"),
                        result.getInt("present_count"), result.getInt("absent_count"),
                        result.getInt("late_count")
                    ));
                }
            }
            return summaries;
        } catch (SQLException exception) {
            throw new IllegalStateException("Không thể tải dữ liệu điểm danh cá nhân", exception);
        }
    }

    public void saveAttendance(int studentId, int subjectId, LocalDate attendanceDate,
                               String status, String note) {
        String sql = """
            INSERT INTO attendance_records(student_id, subject_id, attendance_date, status, note)
            VALUES (?, ?, ?, ?, ?)
            ON CONFLICT(student_id, subject_id, attendance_date) DO UPDATE SET
                status=excluded.status, note=excluded.note
            """;
        try (Connection connection = connect(); PreparedStatement statement = connection.prepareStatement(sql)) {
            ensureStudentAndSubjectExist(connection, studentId, subjectId);
            statement.setInt(1, studentId);
            statement.setInt(2, subjectId);
            statement.setString(3, attendanceDate.toString());
            statement.setString(4, status);
            statement.setString(5, note);
            statement.executeUpdate();
        } catch (SQLException exception) {
            throw new IllegalStateException("Không thể lưu điểm danh", exception);
        }
    }

    public List<TuitionSummary> findTuition() {
        String sql = """
            SELECT r.student_id, s.student_code, s.full_name, r.term,
                   SUM(sub.credits) AS credits,
                   SUM(sub.credits) * ? AS total_amount,
                   COALESCE((SELECT SUM(p.amount) FROM tuition_payments p
                             WHERE p.student_id=r.student_id AND p.term=r.term), 0) AS paid_amount
            FROM course_registrations r
            JOIN students s ON s.id=r.student_id
            JOIN subjects sub ON sub.id=r.subject_id
            GROUP BY r.student_id, s.student_code, s.full_name, r.term
            ORDER BY r.term DESC, s.student_code
            """;
        List<TuitionSummary> summaries = new ArrayList<>();
        try (Connection connection = connect(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, tuitionPerCredit);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    summaries.add(new TuitionSummary(
                        result.getInt("student_id"), result.getString("student_code"),
                        result.getString("full_name"), result.getString("term"),
                        result.getInt("credits"), result.getLong("total_amount"),
                        result.getLong("paid_amount")
                    ));
                }
            }
            return summaries;
        } catch (SQLException exception) {
            throw new IllegalStateException("Không thể tải công nợ học phí", exception);
        }
    }

    public List<TuitionSummary> findTuitionForStudent(int studentId) {
        return findTuition().stream().filter(summary -> summary.studentId() == studentId).toList();
    }

    public void addTuitionPayment(int studentId, String term, long amount, LocalDate paidAt, String note) {
        String sql = "INSERT INTO tuition_payments(student_id, term, amount, paid_at, note) VALUES (?, ?, ?, ?, ?)";
        try (Connection connection = connect(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, studentId);
            statement.setString(2, term.trim());
            statement.setLong(3, amount);
            statement.setString(4, paidAt.toString());
            statement.setString(5, note);
            statement.executeUpdate();
        } catch (SQLException exception) {
            throw new IllegalStateException("Không thể ghi nhận thanh toán học phí", exception);
        }
    }

    public List<TuitionPayment> findTuitionPayments() {
        String sql = """
            SELECT s.student_code, s.full_name, p.term, p.amount, p.paid_at, p.note
            FROM tuition_payments p JOIN students s ON s.id=p.student_id
            ORDER BY p.paid_at DESC, s.student_code
            """;
        List<TuitionPayment> payments = new ArrayList<>();
        try (Connection connection = connect();
             Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(sql)) {
            while (result.next()) {
                payments.add(new TuitionPayment(result.getString("student_code"),
                    result.getString("full_name"), result.getString("term"),
                    result.getLong("amount"), result.getString("paid_at"),
                    result.getString("note")));
            }
            return payments;
        } catch (SQLException exception) {
            throw new IllegalStateException("Không thể tải lịch sử thanh toán học phí", exception);
        }
    }

    public long tuitionPerCredit() {
        return tuitionPerCredit;
    }

    private void ensureStudentAndSubjectExist(Connection connection, int studentId, int subjectId)
        throws SQLException {
        String sql = """
            SELECT EXISTS(SELECT 1 FROM students WHERE id=?)
               AND EXISTS(SELECT 1 FROM subjects WHERE id=?)
            """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, studentId);
            statement.setInt(2, subjectId);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next() || result.getInt(1) != 1) {
                    throw new IllegalArgumentException("Sinh viên hoặc môn học không tồn tại.");
                }
            }
        }
    }

    private Connection connect() throws SQLException {
        return DriverManager.getConnection(databaseUrl);
    }
}
