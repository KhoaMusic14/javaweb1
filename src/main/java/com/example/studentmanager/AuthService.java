package com.example.studentmanager;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.regex.Pattern;

@Service
public class AuthService {
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    private final AccountDao accountDao;
    private final PasswordEncoder passwordEncoder;

    public AuthService(AccountDao accountDao, PasswordEncoder passwordEncoder) {
        this.accountDao = accountDao;
        this.passwordEncoder = passwordEncoder;
    }

    public void register(String fullName, String email, String password, String confirmPassword) {
        String normalizedName = fullName == null ? "" : fullName.trim();
        String normalizedEmail = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);

        if (normalizedName.isBlank() || normalizedName.length() > 100) {
            throw new IllegalArgumentException("Vui lòng nhập họ tên không quá 100 ký tự.");
        }
        if (normalizedEmail.length() > 254 || !EMAIL_PATTERN.matcher(normalizedEmail).matches()) {
            throw new IllegalArgumentException("Địa chỉ email không hợp lệ.");
        }
        validatePassword(password);
        if (!password.equals(confirmPassword)) {
            throw new IllegalArgumentException("Mật khẩu xác nhận không khớp.");
        }

        String passwordHash = passwordEncoder.encode(password);
        if (!accountDao.create(normalizedName, normalizedEmail, passwordHash)) {
            throw new IllegalArgumentException("Email này đã được đăng ký.");
        }
    }

    public void changePassword(String email, String currentPassword, String newPassword, String confirmPassword) {
        Account account = accountDao.findByEmail(email)
            .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy tài khoản."));
        if (!passwordEncoder.matches(currentPassword, account.passwordHash())) {
            throw new IllegalArgumentException("Mật khẩu hiện tại không chính xác.");
        }
        validatePassword(newPassword);
        if (!newPassword.equals(confirmPassword)) {
            throw new IllegalArgumentException("Mật khẩu xác nhận không khớp.");
        }
        accountDao.updatePassword(email, passwordEncoder.encode(newPassword));
    }

    private void validatePassword(String password) {
        if (password == null || password.length() < 8) {
            throw new IllegalArgumentException("Mật khẩu cần có ít nhất 8 ký tự.");
        }
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException("Mật khẩu không được dài quá 72 byte.");
        }
    }
}
