package com.tds.digitization.controller;

import com.tds.digitization.model.User;
import com.tds.digitization.repository.UserRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserRepository userRepo;
    private final AuthHelper authHelper;

    public AuthController(UserRepository userRepo, AuthHelper authHelper) {
        this.userRepo = userRepo;
        this.authHelper = authHelper;
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Map<String, String> body, HttpSession session) {
        String username = body.getOrDefault("username", "").trim();
        String password = body.getOrDefault("password", "").trim();

        if (username.isEmpty() || password.isEmpty()) {
            return AuthHelper.error(HttpStatus.BAD_REQUEST, "Vui lòng nhập đầy đủ Tên đăng nhập và Mật khẩu!");
        }

        User user = userRepo.findByUsername(username).orElse(null);
        if (user == null || !user.getPasswordHash().equals(password)) {
            return AuthHelper.error(HttpStatus.UNAUTHORIZED, "Tên đăng nhập hoặc mật khẩu không chính xác!");
        }

        if (!"ACTIVE".equalsIgnoreCase(user.getStatus())) {
            return AuthHelper.error(HttpStatus.FORBIDDEN, "Tài khoản đã bị khóa. Vui lòng liên hệ Quản trị viên!");
        }

        session.setAttribute(AuthHelper.SESSION_USER_ID, user.getId());

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("success", true);
        result.put("message", "Đăng nhập thành công!");
        result.put("redirectUrl", AuthHelper.defaultRouteForRole(user.getRole()));
        result.put("user", sanitizeUser(user));
        return ResponseEntity.ok(result);
    }

    @PostMapping("/logout")
    public ResponseEntity<?> logout(HttpSession session) {
        session.invalidate();
        return ResponseEntity.ok(Map.of("success", true, "message", "Đã đăng xuất khỏi hệ thống!"));
    }

    @GetMapping("/me")
    public ResponseEntity<?> me(HttpSession session) {
        User user = authHelper.getCurrentUser(session);
        if (user == null) {
            return AuthHelper.error(HttpStatus.UNAUTHORIZED, "Phiên làm việc đã hết hạn hoặc chưa đăng nhập.");
        }
        return ResponseEntity.ok(Map.of("success", true, "user", sanitizeUser(user)));
    }

    public static Map<String, Object> sanitizeUser(User u) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", u.getId());
        m.put("username", u.getUsername());
        m.put("fullName", u.getFullName());
        m.put("email", u.getEmail());
        m.put("role", u.getRole());
        m.put("status", u.getStatus());
        m.put("department", u.getDepartment() != null ? u.getDepartment() : "");
        m.put("createdAt", u.getCreatedAt());
        return m;
    }
}
