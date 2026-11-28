package com.example.studentmanager;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
public class AccountManagementController {
    private static final List<String> ROLES = List.of("ADMIN", "LECTURER", "STUDENT");
    private final AccountDao accountDao;
    private final AuthService authService;

    public AccountManagementController(AccountDao accountDao, AuthService authService) {
        this.accountDao = accountDao;
        this.authService = authService;
    }

    @GetMapping("/tai-khoan")
    public String accounts(Model model) {
        model.addAttribute("accounts", accountDao.findAll());
        model.addAttribute("roles", ROLES);
        return "accounts";
    }

    @PostMapping("/tai-khoan/{id}/vai-tro")
    public String updateRole(@PathVariable int id, @RequestParam String role,
                             Authentication authentication, RedirectAttributes redirect) {
        if (!ROLES.contains(role)) {
            redirect.addFlashAttribute("errorMessage", "Vai trò không hợp lệ.");
            return "redirect:/tai-khoan";
        }
        Account current = accountDao.findByEmail(authentication.getName()).orElseThrow();
        if (current.id() == id && !"ADMIN".equals(role)) {
            redirect.addFlashAttribute("errorMessage", "Bạn không thể tự hạ quyền quản trị của mình.");
            return "redirect:/tai-khoan";
        }
        try {
            accountDao.updateRole(id, role);
        } catch (IllegalArgumentException exception) {
            redirect.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/tai-khoan";
    }

    @PostMapping("/tai-khoan/{id}/xoa")
    public String deleteAccount(@PathVariable int id, Authentication authentication,
                                RedirectAttributes redirect) {
        Account current = accountDao.findByEmail(authentication.getName()).orElseThrow();
        if (current.id() == id) {
            redirect.addFlashAttribute("errorMessage", "Bạn không thể xóa tài khoản đang đăng nhập.");
            return "redirect:/tai-khoan";
        }
        try {
            accountDao.delete(id);
        } catch (IllegalArgumentException exception) {
            redirect.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/tai-khoan";
    }

    @GetMapping("/doi-mat-khau")
    public String changePasswordPage() {
        return "password";
    }

    @PostMapping("/doi-mat-khau")
    public String changePassword(@RequestParam String currentPassword,
                                 @RequestParam String newPassword,
                                 @RequestParam String confirmPassword,
                                 Authentication authentication,
                                 RedirectAttributes redirect) {
        try {
            authService.changePassword(authentication.getName(), currentPassword, newPassword, confirmPassword);
            redirect.addFlashAttribute("successMessage", "Đổi mật khẩu thành công.");
        } catch (IllegalArgumentException exception) {
            redirect.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/doi-mat-khau";
    }
}
