package com.example.studentmanager;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

@Repository
public class AcademicCatalogDao {
    private final String databaseUrl;

    public AcademicCatalogDao(@Value("${student-manager.database-url:jdbc:sqlite:students.db}") String databaseUrl) {
        this.databaseUrl = databaseUrl;
        initialize();
    }

    private void initialize() {
        String classesSql = """
            CREATE TABLE IF NOT EXISTS academic_classes (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                code TEXT NOT NULL UNIQUE,
                name TEXT NOT NULL,
                homeroom_teacher TEXT
            )
            """;
        String subjectsSql = """
            CREATE TABLE IF NOT EXISTS subjects (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                code TEXT NOT NULL UNIQUE,
                name TEXT NOT NULL,
                credits INTEGER NOT NULL CHECK (credits > 0),
                department TEXT,
                prerequisite TEXT
            )
            """;

        try (Connection connection = connect(); Statement statement = connection.createStatement()) {
            statement.execute(classesSql);
            statement.execute(subjectsSql);
        } catch (SQLException exception) {
            throw new IllegalStateException("Không thể khởi tạo danh mục lớp học và môn học", exception);
        }
    }

    public List<AcademicClass> findClasses() {
        String sql = """
            SELECT c.id, c.code, c.name, c.homeroom_teacher, COUNT(s.id) AS student_count
            FROM academic_classes c
            LEFT JOIN students s ON s.class_id = c.id
            GROUP BY c.id, c.code, c.name, c.homeroom_teacher
            ORDER BY c.name
            """;
        List<AcademicClass> classes = new ArrayList<>();
        try (Connection connection = connect();
             Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(sql)) {
            while (result.next()) {
                classes.add(new AcademicClass(
                    result.getInt("id"),
                    result.getString("code"),
                    result.getString("name"),
                    result.getString("homeroom_teacher"),
                    result.getInt("student_count")
                ));
            }
            return classes;
        } catch (SQLException exception) {
            throw new IllegalStateException("Không thể tải danh sách lớp học", exception);
        }
    }

    public List<Subject> findSubjects() {
        String sql = "SELECT * FROM subjects ORDER BY name";
        List<Subject> subjects = new ArrayList<>();
        try (Connection connection = connect();
             Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(sql)) {
            while (result.next()) {
                subjects.add(mapSubject(result));
            }
            return subjects;
        } catch (SQLException exception) {
            throw new IllegalStateException("Không thể tải danh sách môn học", exception);
        }
    }

    public AcademicClass findClassById(int id) {
        String sql = """
            SELECT c.id, c.code, c.name, c.homeroom_teacher, COUNT(s.id) AS student_count
            FROM academic_classes c LEFT JOIN students s ON s.class_id=c.id
            WHERE c.id=? GROUP BY c.id
            """;
        try (Connection connection = connect(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            try (ResultSet result = statement.executeQuery()) {
                return result.next()
                    ? new AcademicClass(result.getInt("id"), result.getString("code"),
                        result.getString("name"), result.getString("homeroom_teacher"),
                        result.getInt("student_count"))
                    : null;
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Không thể tải thông tin lớp học", exception);
        }
    }

    public Subject findSubjectById(int id) {
        String sql = "SELECT * FROM subjects WHERE id=?";
        try (Connection connection = connect(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? mapSubject(result) : null;
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Không thể tải thông tin môn học", exception);
        }
    }

    public void saveClass(AcademicClass academicClass) {
        String sql = academicClass.id() == null
            ? "INSERT INTO academic_classes(code, name, homeroom_teacher) VALUES (?, ?, ?)"
            : "UPDATE academic_classes SET code=?, name=?, homeroom_teacher=? WHERE id=?";
        try (Connection connection = connect(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, academicClass.code().trim());
            statement.setString(2, academicClass.name().trim());
            statement.setString(3, academicClass.homeroomTeacher());
            if (academicClass.id() != null) {
                statement.setInt(4, academicClass.id());
            }
            if (statement.executeUpdate() == 0) {
                throw new IllegalArgumentException("Lớp học không tồn tại.");
            }
        } catch (SQLException exception) {
            if (exception.getErrorCode() == 19) {
                throw new IllegalArgumentException("Mã lớp đã tồn tại hoặc dữ liệu lớp không hợp lệ.");
            }
            throw new IllegalStateException("Không thể lưu thông tin lớp học", exception);
        }
    }

    public void deleteClass(int id) {
        String sql = "DELETE FROM academic_classes WHERE id=? AND NOT EXISTS (SELECT 1 FROM students WHERE class_id=?)";
        try (Connection connection = connect(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            statement.setInt(2, id);
            if (statement.executeUpdate() == 0) {
                throw new IllegalArgumentException("Không thể xóa lớp đang có sinh viên hoặc lớp không tồn tại.");
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Không thể xóa lớp học", exception);
        }
    }

    public void saveSubject(Subject subject) {
        String sql = subject.id() == null
            ? "INSERT INTO subjects(code, name, credits, department, prerequisite) VALUES (?, ?, ?, ?, ?)"
            : "UPDATE subjects SET code=?, name=?, credits=?, department=?, prerequisite=? WHERE id=?";
        try (Connection connection = connect(); PreparedStatement statement = connection.prepareStatement(sql)) {
            bindSubject(statement, subject);
            if (subject.id() != null) {
                statement.setInt(6, subject.id());
            }
            if (statement.executeUpdate() == 0) {
                throw new IllegalArgumentException("Môn học không tồn tại.");
            }
        } catch (SQLException exception) {
            if (exception.getErrorCode() == 19) {
                throw new IllegalArgumentException("Mã môn đã tồn tại hoặc số tín chỉ không hợp lệ.");
            }
            throw new IllegalStateException("Không thể lưu thông tin môn học", exception);
        }
    }

    public void deleteSubject(int id) {
        String sql = """
            DELETE FROM subjects WHERE id=?
            AND NOT EXISTS (SELECT 1 FROM course_registrations WHERE subject_id=?)
            AND NOT EXISTS (SELECT 1 FROM attendance_records WHERE subject_id=?)
            """;
        try (Connection connection = connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            statement.setInt(2, id);
            statement.setInt(3, id);
            if (statement.executeUpdate() == 0) {
                throw new IllegalArgumentException("Không thể xóa môn học đã có đăng ký hoặc môn học không tồn tại.");
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Không thể xóa môn học", exception);
        }
    }

    private void bindSubject(PreparedStatement statement, Subject subject) throws SQLException {
        statement.setString(1, subject.code().trim());
        statement.setString(2, subject.name().trim());
        statement.setInt(3, subject.credits());
        statement.setString(4, subject.department());
        statement.setString(5, subject.prerequisite());
    }

    private Subject mapSubject(ResultSet result) throws SQLException {
        return new Subject(
            result.getInt("id"),
            result.getString("code"),
            result.getString("name"),
            result.getInt("credits"),
            result.getString("department"),
            result.getString("prerequisite")
        );
    }

    private Connection connect() throws SQLException {
        return DriverManager.getConnection(databaseUrl);
    }
}
