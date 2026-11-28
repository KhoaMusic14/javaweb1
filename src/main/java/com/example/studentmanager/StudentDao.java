



package com.example.studentmanager;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

@Repository
public class StudentDao {
    private final String databaseUrl;

    public StudentDao(@Value("${student-manager.database-url:jdbc:sqlite:students.db}") String databaseUrl) {
        this.databaseUrl = databaseUrl;
        initialize();
    }

    private void initialize() {
        String sql = """
            CREATE TABLE IF NOT EXISTS students (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                student_code TEXT NOT NULL UNIQUE,
                full_name TEXT NOT NULL,
                date_of_birth TEXT,
                gender TEXT,
                email TEXT,
                major TEXT,
                gpa REAL NOT NULL DEFAULT 0
            )
            """;

        try (Connection connection = connect(); Statement statement = connection.createStatement()) {
            statement.execute(sql);
            ensureColumn(connection, "address", "TEXT");
            ensureColumn(connection, "phone", "TEXT");
            ensureColumn(connection, "avatar_path", "TEXT");
            ensureColumn(connection, "faculty", "TEXT");
            ensureColumn(connection, "class_id", "INTEGER");
            ensureColumn(connection, "cohort", "TEXT");
        } catch (SQLException exception) {
            throw new IllegalStateException("Không thể khởi tạo cơ sở dữ liệu", exception);
        }
    }

    private void ensureColumn(Connection connection, String column, String type) throws SQLException {
        try (Statement statement = connection.createStatement();
             ResultSet columns = statement.executeQuery("PRAGMA table_info(students)")) {
            while (columns.next()) {
                if (column.equalsIgnoreCase(columns.getString("name"))) {
                    return;
                }
            }
        }
        try (Statement statement = connection.createStatement()) {
            statement.execute("ALTER TABLE students ADD COLUMN " + column + " " + type);
        }
    }

    private Connection connect() throws SQLException {
        return DriverManager.getConnection(databaseUrl);
    }

    public List<Student> findAll() {
        return findByKeyword(null);
    }

    public List<String> findFaculties() {
        List<String> faculties = new ArrayList<>();
        String sql = "SELECT DISTINCT faculty FROM students WHERE faculty IS NOT NULL AND TRIM(faculty) <> '' ORDER BY faculty";
        try (Connection connection = connect();
             Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(sql)) {
            while (result.next()) {
                faculties.add(result.getString("faculty"));
            }
            return faculties;
        } catch (SQLException exception) {
            throw new IllegalStateException("Không thể tải danh sách khoa", exception);
        }
    }

    public List<Student> findByKeyword(String keyword) {
        return findByFilters(keyword, null, null);
    }

    public List<Student> findByFilters(String keyword, Integer classId, String faculty) {
        List<Student> students = new ArrayList<>();
        String sql = "SELECT students.*, academic_classes.name AS class_name FROM students " +
            "LEFT JOIN academic_classes ON academic_classes.id = students.class_id";
        boolean hasWhere = false;
        if (keyword != null && !keyword.isBlank()) {
            sql += " WHERE (student_code LIKE ? OR full_name LIKE ? OR email LIKE ? OR major LIKE ? " +
                "OR phone LIKE ? OR faculty LIKE ? OR academic_classes.name LIKE ?)";
            hasWhere = true;
        }
        if (classId != null) {
            sql += hasWhere ? " AND students.class_id=?" : " WHERE students.class_id=?";
            hasWhere = true;
        }
        if (faculty != null && !faculty.isBlank()) {
            sql += hasWhere ? " AND students.faculty=?" : " WHERE students.faculty=?";
        }
        sql += " ORDER BY students.id DESC";

        try (Connection connection = connect(); PreparedStatement statement = connection.prepareStatement(sql)) {
            int parameterIndex = 1;
            if (keyword != null && !keyword.isBlank()) {
                String value = "%" + keyword.trim() + "%";
                for (int index = 1; index <= 7; index++) {
                    statement.setString(parameterIndex++, value);
                }
            }
            if (classId != null) {
                statement.setInt(parameterIndex++, classId);
            }
            if (faculty != null && !faculty.isBlank()) {
                statement.setString(parameterIndex, faculty.trim());
            }

            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    students.add(mapStudent(result));
                }
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Không thể tải danh sách sinh viên", exception);
        }
        return students;
    }

    public Student findById(int id) {
        String sql = """
            SELECT students.*, academic_classes.name AS class_name
            FROM students LEFT JOIN academic_classes ON academic_classes.id=students.class_id
            WHERE students.id=?
            """;
        try (Connection connection = connect(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? mapStudent(result) : null;
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Không thể tải thông tin sinh viên", exception);
        }
    }

    public Student findByEmail(String email) {
        String sql = """
            SELECT students.*, academic_classes.name AS class_name
            FROM students LEFT JOIN academic_classes ON academic_classes.id=students.class_id
            WHERE LOWER(students.email)=LOWER(?)
            """;
        try (Connection connection = connect(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, email);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    return null;
                }
                Student student = mapStudent(result);
                if (result.next()) {
                    throw new IllegalStateException("Email sinh viên đang được liên kết với nhiều hồ sơ.");
                }
                return student;
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Không thể tải hồ sơ sinh viên", exception);
        }
    }

    public void insert(Student student) {
        String sql = """
            INSERT INTO students(student_code, full_name, date_of_birth, gender, email, major, gpa,
                                 address, phone, avatar_path, faculty, class_id, cohort)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;
        executeUpdate(sql, student);
    }

    public void update(Student student) {
        String sql = """
            UPDATE students SET student_code=?, full_name=?, date_of_birth=?, gender=?,
                               email=?, major=?, gpa=?, address=?, phone=?, avatar_path=?,
                               faculty=?, class_id=?, cohort=? WHERE id=?
            """;
        try (Connection connection = connect(); PreparedStatement statement = connection.prepareStatement(sql)) {
            bindStudent(statement, student);
            statement.setInt(14, student.getId());
            statement.executeUpdate();
        } catch (SQLException exception) {
            if (exception.getErrorCode() == 19) {
                throw new IllegalArgumentException("Mã sinh viên đã tồn tại hoặc dữ liệu hồ sơ không hợp lệ.");
            }
            throw new IllegalStateException("Không thể cập nhật sinh viên", exception);
        }
    }

    public void delete(int id) {
        try (Connection connection = connect()) {
            connection.setAutoCommit(false);
            try {
                for (String table : List.of("attendance_records", "grade_records", "course_registrations", "tuition_payments")) {
                    try (PreparedStatement related = connection.prepareStatement(
                        "DELETE FROM " + table + " WHERE student_id=?")) {
                        related.setInt(1, id);
                        related.executeUpdate();
                    }
                }
                try (PreparedStatement statement = connection.prepareStatement("DELETE FROM students WHERE id=?")) {
                    statement.setInt(1, id);
                    statement.executeUpdate();
                }
                connection.commit();
            } catch (SQLException exception) {
                connection.rollback();
                throw exception;
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Không thể xóa sinh viên", exception);
        }
    }

    private void executeUpdate(String sql, Student student) {
        try (Connection connection = connect(); PreparedStatement statement = connection.prepareStatement(sql)) {
            bindStudent(statement, student);
            statement.executeUpdate();
        } catch (SQLException exception) {
            if (exception.getErrorCode() == 19) {
                throw new IllegalArgumentException("Mã sinh viên đã tồn tại hoặc dữ liệu hồ sơ không hợp lệ.");
            }
            throw new IllegalStateException("Không thể lưu sinh viên", exception);
        }
    }

    private void bindStudent(PreparedStatement statement, Student student) throws SQLException {
        statement.setString(1, student.getStudentCode());
        statement.setString(2, student.getFullName());
        statement.setString(3, student.getDateOfBirth());
        statement.setString(4, student.getGender());
        statement.setString(5, student.getEmail());
        statement.setString(6, student.getMajor());
        statement.setDouble(7, student.getGpa());
        statement.setString(8, student.getAddress());
        statement.setString(9, student.getPhone());
        statement.setString(10, student.getAvatarPath());
        statement.setString(11, student.getFaculty());
        if (student.getClassId() == null) {
            statement.setNull(12, Types.INTEGER);
        } else {
            statement.setInt(12, student.getClassId());
        }
        statement.setString(13, student.getCohort());
    }

    private Student mapStudent(ResultSet result) throws SQLException {
        int classIdValue = result.getInt("class_id");
        Integer classId = result.wasNull() ? null : classIdValue;
        Student student = new Student(
            result.getInt("id"),
            result.getString("student_code"),
            result.getString("full_name"),
            result.getString("date_of_birth"),
            result.getString("gender"),
            result.getString("email"),
            result.getString("major"),
            result.getDouble("gpa"),
            result.getString("address"),
            result.getString("phone"),
            result.getString("avatar_path"),
            result.getString("faculty"),
            classId,
            result.getString("cohort")
        );
        student.setClassName(result.getString("class_name"));
        return student;
    }
}
