package com.example.studentmanager;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class AuthController {
    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @GetMapping("/login")
    public String login(@RequestParam(defaultValue = "login") String mode,
                        @RequestParam(required = false) String error,
                        @RequestParam(required = false) String logout,
                        @RequestParam(required = false) String registered,
                        Model model) {
        model.addAttribute("authMode", "register".equals(mode) ? "register" : "login");
        if (error != null) {
            model.addAttribute("errorMessage", "Email hoặc mật khẩu không chính xác.");
        } else if (logout != null) {
            model.addAttribute("successMessage", "Bạn đã đăng xuất an toàn.");
        } else if (registered != null) {
            model.addAttribute("successMessage", "Tạo tài khoản thành công. Hãy đăng nhập.");
        }
        return "login";
    }

    @GetMapping("/register")
    public String register(Model model) {
        model.addAttribute("authMode", "register");
        return "login";
    }

    @PostMapping("/register")
    public String register(@RequestParam String fullName,
                           @RequestParam String email,
                           @RequestParam String password,
                           @RequestParam String confirmPassword,
                           Model model) {
        try {
            authService.register(fullName, email, password, confirmPassword);
            return "redirect:/login?registered";
        } catch (IllegalArgumentException exception) {
            model.addAttribute("authMode", "register");
            model.addAttribute("errorMessage", exception.getMessage());
            model.addAttribute("fullName", fullName);
            model.addAttribute("email", email);
            return "login";
        }
    }
}
