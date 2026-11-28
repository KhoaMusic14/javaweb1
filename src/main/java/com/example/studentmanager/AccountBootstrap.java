package com.example.studentmanager;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.Locale;

@Component
public class AccountBootstrap implements ApplicationRunner {
    private final AccountDao accountDao;
    private final String administratorEmail;

    public AccountBootstrap(AccountDao accountDao,
                            @Value("${student-manager.bootstrap-admin-email:}") String administratorEmail) {
        this.accountDao = accountDao;
        this.administratorEmail = administratorEmail.trim().toLowerCase(Locale.ROOT);
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!administratorEmail.isBlank()) {
            accountDao.promoteBootstrapAdmin(administratorEmail);
        }
    }
}
