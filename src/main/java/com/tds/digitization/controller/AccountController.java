package com.tds.digitization.controller;

import com.tds.digitization.model.User;
import com.tds.digitization.repository.UserRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/accounts")
public class AccountController {

    private final UserRepository userRepo;
    private final AuthHelper authHelper;

    public AccountController(UserRepository userRepo, AuthHelper authHelper) {
        this.userRepo = userRepo;
        this.authHelper = authHelper;
    }

    private User requireAdmin(HttpSession session) {
        User u = authHelper.getCurrentUser(session);
        if (u == null || !"ADMIN".equals(u.getRole())) return null;
        return u;
    }

    @GetMapping
    public ResponseEntity<?> list(HttpSession session) {
        if (requireAdmin(session) == null) {
            return AuthHelper.error(HttpStatus.FORBIDDEN, "Chỉ Quản trị viên (ADMIN) mới có quyền truy cập chức năng này.");
        }
        List<Map<String, Object>> users = userRepo.findAll().stream()
                .map(AuthController::sanitizeUser)
                .toList();
        return ResponseEntity.ok(Map.of("success", true, "data", users));
    }

    @PostMapping
    public ResponseEntity<?> create(@RequestBody Map<String, String> body, HttpSession session) {
        if (requireAdmin(session) == null) {
            return AuthHelper.error(HttpStatus.FORBIDDEN, "Không có quyền thực hiện.");
        }
        String fullName = body.getOrDefault("fullName", "").trim();
        String username = body.getOrDefault("username", "").trim();
        String password = body.getOrDefault("password", "").trim();
        String email = body.getOrDefault("email", "").trim();
        String role = body.getOrDefault("role", "STAFF").trim().toUpperCase();
        String department = body.getOrDefault("department", "").trim();

        if (fullName.isEmpty() || username.isEmpty() || password.isEmpty() || email.isEmpty()) {
            return AuthHelper.error(HttpStatus.BAD_REQUEST, "Vui lòng nhập đầy đủ họ tên, tên đăng nhập, mật khẩu và email!");
        }
        if (userRepo.existsByUsername(username)) {
            return AuthHelper.error(HttpStatus.CONFLICT, "Tên đăng nhập '" + username + "' đã tồn tại trong hệ thống!");
        }
        if (!List.of("STAFF", "MANAGER", "ADMIN").contains(role)) {
            return AuthHelper.error(HttpStatus.BAD_REQUEST, "Vai trò không hợp lệ!");
        }

        User user = new User();
        user.setFullName(fullName);
        user.setUsername(username);
        user.setPasswordHash(password);
        user.setEmail(email);
        user.setRole(role);
        user.setStatus("ACTIVE");
        user.setDepartment(department);
        userRepo.save(user);

        return ResponseEntity.ok(Map.of("success", true, "message", "Thêm tài khoản mới thành công!", "data", AuthController.sanitizeUser(user)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> update(@PathVariable Long id, @RequestBody Map<String, String> body, HttpSession session) {
        if (requireAdmin(session) == null) {
            return AuthHelper.error(HttpStatus.FORBIDDEN, "Không có quyền thực hiện.");
        }
        User user = userRepo.findById(id).orElse(null);
        if (user == null) {
            return AuthHelper.error(HttpStatus.NOT_FOUND, "Không tìm thấy tài khoản.");
        }

        String fullName = body.getOrDefault("fullName", "").trim();
        String email = body.getOrDefault("email", "").trim();
        String role = body.getOrDefault("role", user.getRole()).trim().toUpperCase();
        String password = body.getOrDefault("password", "").trim();
        String department = body.getOrDefault("department", "").trim();

        if (fullName.isEmpty() || email.isEmpty()) {
            return AuthHelper.error(HttpStatus.BAD_REQUEST, "Họ tên và Email không được để trống!");
        }
        if (!List.of("STAFF", "MANAGER", "ADMIN").contains(role)) {
            return AuthHelper.error(HttpStatus.BAD_REQUEST, "Vai trò không hợp lệ!");
        }

        user.setFullName(fullName);
        user.setEmail(email);
        user.setRole(role);
        user.setDepartment(department);
        if (!password.isEmpty()) {
            user.setPasswordHash(password);
        }
        userRepo.save(user);

        return ResponseEntity.ok(Map.of("success", true, "message", "Cập nhật thông tin & phân quyền thành công!", "data", AuthController.sanitizeUser(user)));
    }

    @PatchMapping("/{id}/toggle-status")
    public ResponseEntity<?> toggleStatus(@PathVariable Long id, HttpSession session) {
        User admin = requireAdmin(session);
        if (admin == null) {
            return AuthHelper.error(HttpStatus.FORBIDDEN, "Không có quyền thực hiện.");
        }
        if (admin.getId().equals(id)) {
            return AuthHelper.error(HttpStatus.BAD_REQUEST, "Không thể tự khóa tài khoản đang đăng nhập!");
        }
        User user = userRepo.findById(id).orElse(null);
        if (user == null) {
            return AuthHelper.error(HttpStatus.NOT_FOUND, "Không tìm thấy tài khoản.");
        }
        String newStatus = "ACTIVE".equals(user.getStatus()) ? "LOCKED" : "ACTIVE";
        user.setStatus(newStatus);
        userRepo.save(user);
        String msg = "ACTIVE".equals(newStatus) ? "Đã mở khóa tài khoản!" : "Đã khóa tài khoản!";
        return ResponseEntity.ok(Map.of("success", true, "message", msg, "data", AuthController.sanitizeUser(user)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(@PathVariable Long id, HttpSession session) {
        User admin = requireAdmin(session);
        if (admin == null) {
            return AuthHelper.error(HttpStatus.FORBIDDEN, "Không có quyền thực hiện.");
        }
        if (admin.getId().equals(id)) {
            return AuthHelper.error(HttpStatus.BAD_REQUEST, "Không thể tự xóa tài khoản đang đăng nhập!");
        }
        User user = userRepo.findById(id).orElse(null);
        if (user == null) {
            return AuthHelper.error(HttpStatus.NOT_FOUND, "Không tìm thấy tài khoản.");
        }
        try {
            userRepo.delete(user);
            return ResponseEntity.ok(Map.of("success", true, "message", "Đã xóa tài khoản thành công!"));
        } catch (Exception e) {
            return AuthHelper.error(HttpStatus.CONFLICT, "Không thể xóa tài khoản đã phát sinh hồ sơ số hóa. Hãy sử dụng chức năng Khóa tài khoản.");
        }
    }
}
