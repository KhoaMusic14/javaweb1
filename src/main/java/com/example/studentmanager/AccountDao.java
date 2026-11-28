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
import java.util.Optional;

@Repository
public class AccountDao {
    private final String databaseUrl;

    public AccountDao(@Value("${student-manager.database-url:jdbc:sqlite:students.db}") String databaseUrl) {
        this.databaseUrl = databaseUrl;
        initialize();
    }

    private void initialize() {
        String sql = """
            CREATE TABLE IF NOT EXISTS accounts (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                full_name TEXT NOT NULL,
                email TEXT NOT NULL COLLATE NOCASE UNIQUE,
                password_hash TEXT NOT NULL,
                role TEXT NOT NULL DEFAULT 'STUDENT'
            )
            """;

        try (Connection connection = connect(); Statement statement = connection.createStatement()) {
            statement.execute(sql);
            ensureRoleColumn(connection);
        } catch (SQLException exception) {
            throw new IllegalStateException("Không thể khởi tạo cơ sở dữ liệu tài khoản", exception);
        }
    }

    private void ensureRoleColumn(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement();
             ResultSet columns = statement.executeQuery("PRAGMA table_info(accounts)")) {
            while (columns.next()) {
                if ("role".equalsIgnoreCase(columns.getString("name"))) {
                    return;
                }
            }
        }
        try (Statement statement = connection.createStatement()) {
            statement.execute("ALTER TABLE accounts ADD COLUMN role TEXT NOT NULL DEFAULT 'STUDENT'");
        }
    }

    private Connection connect() throws SQLException {
        return DriverManager.getConnection(databaseUrl);
    }

    public Optional<Account> findByEmail(String email) {
        String sql = "SELECT id, full_name, email, password_hash, role FROM accounts WHERE email = ?";
        try (Connection connection = connect(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, email);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    return Optional.empty();
                }
                return Optional.of(mapAccount(result));
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Không thể tải thông tin tài khoản", exception);
        }
    }

    public boolean create(String fullName, String email, String passwordHash) {
        String sql = """
            INSERT INTO accounts (full_name, email, password_hash, role)
            VALUES (?, ?, ?, 'STUDENT')
            ON CONFLICT(email) DO NOTHING
            """;
        try (Connection connection = connect(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, fullName);
            statement.setString(2, email);
            statement.setString(3, passwordHash);
            return statement.executeUpdate() == 1;
        } catch (SQLException exception) {
            throw new IllegalStateException("Không thể tạo tài khoản", exception);
        }
    }

    public List<AccountSummary> findAll() {
        String sql = "SELECT id, full_name, email, role FROM accounts ORDER BY full_name";
        List<AccountSummary> accounts = new ArrayList<>();
        try (Connection connection = connect();
             Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(sql)) {
            while (result.next()) {
                accounts.add(new AccountSummary(result.getInt("id"),
                    result.getString("full_name"), result.getString("email"),
                    result.getString("role")));
            }
            return accounts;
        } catch (SQLException exception) {
            throw new IllegalStateException("Không thể tải danh sách tài khoản", exception);
        }
    }

    public void updateRole(int id, String role) {
        if (!List.of("ADMIN", "LECTURER", "STUDENT").contains(role)) {
            throw new IllegalArgumentException("Vai trò không hợp lệ.");
        }
        String sql = "UPDATE accounts SET role=? WHERE id=?";
        try (Connection connection = connect()) {
            if (!"ADMIN".equals(role) && isLastAdministrator(connection, id)) {
                throw new IllegalArgumentException("Không thể hạ quyền quản trị viên cuối cùng.");
            }
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, role);
                statement.setInt(2, id);
                if (statement.executeUpdate() == 0) {
                    throw new IllegalArgumentException("Tài khoản không tồn tại.");
                }
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Không thể cập nhật vai trò tài khoản", exception);
        }
    }

    private boolean isLastAdministrator(Connection connection, int accountId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM accounts WHERE role='ADMIN'";
        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(sql)) {
            if (!result.next() || result.getInt(1) > 1) {
                return false;
            }
        }
        try (PreparedStatement statement = connection.prepareStatement(
            "SELECT role FROM accounts WHERE id=?")) {
            statement.setInt(1, accountId);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() && "ADMIN".equals(result.getString("role"));
            }
        }
    }

    public void updatePassword(String email, String passwordHash) {
        try (Connection connection = connect();
             PreparedStatement statement = connection.prepareStatement(
                 "UPDATE accounts SET password_hash=? WHERE email=?")) {
            statement.setString(1, passwordHash);
            statement.setString(2, email);
            if (statement.executeUpdate() == 0) {
                throw new IllegalArgumentException("Tài khoản không tồn tại.");
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Không thể cập nhật mật khẩu", exception);
        }
    }

    public void promoteBootstrapAdmin(String email) {
        try (Connection connection = connect();
             PreparedStatement statement = connection.prepareStatement(
                 "UPDATE accounts SET role='ADMIN' WHERE email=?")) {
            statement.setString(1, email);
            if (statement.executeUpdate() == 0) {
                throw new IllegalStateException("Không tìm thấy tài khoản quản trị đã cấu hình: " + email);
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Không thể thiết lập tài khoản quản trị ban đầu", exception);
        }
    }

    public void delete(int id) {
        try (Connection connection = connect()) {
            if (isLastAdministrator(connection, id)) {
                throw new IllegalArgumentException("Không thể xóa quản trị viên cuối cùng.");
            }
            try (PreparedStatement statement = connection.prepareStatement("DELETE FROM accounts WHERE id=?")) {
                statement.setInt(1, id);
                if (statement.executeUpdate() == 0) {
                    throw new IllegalArgumentException("Tài khoản không tồn tại.");
                }
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Không thể xóa tài khoản", exception);
        }
    }

    private Account mapAccount(ResultSet result) throws SQLException {
        return new Account(result.getInt("id"), result.getString("full_name"),
            result.getString("email"), result.getString("password_hash"),
            result.getString("role"));
    }
}
