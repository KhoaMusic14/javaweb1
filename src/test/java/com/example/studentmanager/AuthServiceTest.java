package com.example.studentmanager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.eq;

class AuthServiceTest {
    private AccountDao accountDao;
    private BCryptPasswordEncoder passwordEncoder;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        accountDao = mock(AccountDao.class);
        passwordEncoder = new BCryptPasswordEncoder();
        authService = new AuthService(accountDao, passwordEncoder);
    }

    @Test
    void registrationNormalizesEmailAndStoresOnlyPasswordHash() {
        when(accountDao.create(anyString(), anyString(), anyString())).thenReturn(true);

        authService.register("  Nguyễn An  ", "  AN@example.com ", "strongPass8", "strongPass8");

        org.mockito.ArgumentCaptor<String> name = org.mockito.ArgumentCaptor.forClass(String.class);
        org.mockito.ArgumentCaptor<String> email = org.mockito.ArgumentCaptor.forClass(String.class);
        org.mockito.ArgumentCaptor<String> passwordHash = org.mockito.ArgumentCaptor.forClass(String.class);
        verify(accountDao).create(name.capture(), email.capture(), passwordHash.capture());

        assertEquals("Nguyễn An", name.getValue());
        assertEquals("an@example.com", email.getValue());
        assertFalse("strongPass8".equals(passwordHash.getValue()));
        assertTrue(passwordEncoder.matches("strongPass8", passwordHash.getValue()));
    }

    @Test
    void registrationRejectsMismatchedPasswords() {
        assertThrows(IllegalArgumentException.class,
            () -> authService.register("Nguyễn An", "an@example.com", "strongPass8", "differentPass"));
    }

    @Test
    void registrationRejectsEmailAlreadyInUse() {
        when(accountDao.create(anyString(), anyString(), anyString())).thenReturn(false);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
            () -> authService.register("Nguyễn An", "an@example.com", "strongPass8", "strongPass8"));

        assertEquals("Email này đã được đăng ký.", exception.getMessage());
    }

    @Test
    void passwordChangeVerifiesCurrentPasswordAndStoresNewHash() {
        String oldHash = passwordEncoder.encode("oldPass123");
        when(accountDao.findByEmail("an@example.com"))
            .thenReturn(java.util.Optional.of(new Account(1, "Nguyễn An", "an@example.com", oldHash, "STUDENT")));

        authService.changePassword("an@example.com", "oldPass123", "newPass123", "newPass123");

        org.mockito.ArgumentCaptor<String> newHash = org.mockito.ArgumentCaptor.forClass(String.class);
        verify(accountDao).updatePassword(eq("an@example.com"), newHash.capture());
        assertTrue(passwordEncoder.matches("newPass123", newHash.getValue()));
    }
}
