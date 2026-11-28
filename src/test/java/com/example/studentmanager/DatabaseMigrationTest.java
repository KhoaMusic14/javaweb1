package com.example.studentmanager;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class DatabaseMigrationTest {
    @TempDir
    Path temporaryDirectory;

    @Test
    void addsStudentProfileColumnsWithoutLosingExistingRecords() throws Exception {
        String databaseUrl = "jdbc:sqlite:" + temporaryDirectory.resolve("legacy-students.db");
        try (Connection connection = DriverManager.getConnection(databaseUrl);
             Statement statement = connection.createStatement()) {
            statement.execute("""
                CREATE TABLE students (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    student_code TEXT NOT NULL UNIQUE,
                    full_name TEXT NOT NULL,
                    date_of_birth TEXT,
                    gender TEXT,
                    email TEXT,
                    major TEXT,
                    gpa REAL NOT NULL DEFAULT 0
                )
                """);
            statement.execute("""
                INSERT INTO students(student_code, full_name, email, major, gpa)
                VALUES ('SV-OLD', 'Sinh viên cũ', 'old@example.com', 'CNTT', 3.2)
                """);
        }

        StudentDao studentDao = new StudentDao(databaseUrl);
        new AcademicCatalogDao(databaseUrl);
        Student existingStudent = studentDao.findByKeyword("SV-OLD").get(0);

        assertEquals("SV-OLD", existingStudent.getStudentCode());
        assertEquals("Sinh viên cũ", existingStudent.getFullName());
        assertEquals(3.2, existingStudent.getGpa(), 0.001);
        assertNull(existingStudent.getAddress());
    }

    @Test
    void addsSafeStudentRoleToLegacyAccountsAndSupportsAdminPromotion() throws Exception {
        String databaseUrl = "jdbc:sqlite:" + temporaryDirectory.resolve("legacy-accounts.db");
        try (Connection connection = DriverManager.getConnection(databaseUrl);
             Statement statement = connection.createStatement()) {
            statement.execute("""
                CREATE TABLE accounts (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    full_name TEXT NOT NULL,
                    email TEXT NOT NULL COLLATE NOCASE UNIQUE,
                    password_hash TEXT NOT NULL
                )
                """);
            statement.execute("""
                INSERT INTO accounts(full_name, email, password_hash)
                VALUES ('Quản trị viên', 'admin@example.com', 'test-hash')
                """);
        }

        AccountDao accountDao = new AccountDao(databaseUrl);

        assertEquals("STUDENT", accountDao.findByEmail("admin@example.com").orElseThrow().role());
        accountDao.promoteBootstrapAdmin("admin@example.com");
        assertEquals("ADMIN", accountDao.findByEmail("admin@example.com").orElseThrow().role());
    }
}
