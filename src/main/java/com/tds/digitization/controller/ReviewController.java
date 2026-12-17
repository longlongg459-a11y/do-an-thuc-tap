package com.tds.digitization.controller;

import com.tds.digitization.model.RecordEntity;
import com.tds.digitization.model.User;
import com.tds.digitization.repository.RecordRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/review")
public class ReviewController {

    private final RecordRepository recordRepo;
    private final RecordController recordController;
    private final AuthHelper authHelper;

    public ReviewController(RecordRepository recordRepo, RecordController recordController, AuthHelper authHelper) {
        this.recordRepo = recordRepo;
        this.recordController = recordController;
        this.authHelper = authHelper;
    }

    @GetMapping
    public ResponseEntity<?> getReviewQueue(HttpSession session) {
        if (authHelper.getCurrentUser(session) == null) {
            return AuthHelper.error(HttpStatus.UNAUTHORIZED, "Chưa đăng nhập.");
        }
        List<Map<String, Object>> pending = recordRepo.findByStatusOrderByUpdatedAtDesc("Chờ kiểm duyệt").stream()
                .map(recordController::toDto)
                .toList();
        List<Map<String, Object>> history = recordRepo.findAllByOrderByUpdatedAtDesc().stream()
                .filter(r -> "Đã duyệt & Lưu trữ".equals(r.getStatus()) || "Yêu cầu chỉnh sửa".equals(r.getStatus()))
                .map(recordController::toDto)
                .toList();
        return ResponseEntity.ok(Map.of("success", true, "pending", pending, "history", history));
    }

    @PostMapping("/{id}/approve")
    public ResponseEntity<?> approve(@PathVariable Long id, @RequestBody(required = false) Map<String, String> body, HttpSession session) {
        User currentUser = authHelper.getCurrentUser(session);
        if (currentUser == null || (!"STAFF".equals(currentUser.getRole()) && !"ADMIN".equals(currentUser.getRole()))) {
            return AuthHelper.error(HttpStatus.FORBIDDEN, "Không có quyền kiểm duyệt hồ sơ.");
        }
        RecordEntity r = recordRepo.findById(id).orElse(null);
        if (r == null) {
            return AuthHelper.error(HttpStatus.NOT_FOUND, "Không tìm thấy hồ sơ.");
        }
        String note = body != null ? body.getOrDefault("reviewNote", "").trim() : "";
        r.setStatus("Đã duyệt & Lưu trữ");
        r.setReviewNote(note.isEmpty() ? "Đạt tiêu chuẩn kỹ thuật số hóa." : note);
        recordRepo.save(r);

        return ResponseEntity.ok(Map.of("success", true, "message", "Đã phê duyệt lưu trữ hồ sơ " + r.getCode() + "!"));
    }

    @PostMapping("/{id}/reject")
    public ResponseEntity<?> reject(@PathVariable Long id, @RequestBody Map<String, String> body, HttpSession session) {
        User currentUser = authHelper.getCurrentUser(session);
        if (currentUser == null || (!"STAFF".equals(currentUser.getRole()) && !"ADMIN".equals(currentUser.getRole()))) {
            return AuthHelper.error(HttpStatus.FORBIDDEN, "Không có quyền kiểm duyệt hồ sơ.");
        }
        RecordEntity r = recordRepo.findById(id).orElse(null);
        if (r == null) {
            return AuthHelper.error(HttpStatus.NOT_FOUND, "Không tìm thấy hồ sơ.");
        }
        String reason = body != null ? body.getOrDefault("reviewNote", "").trim() : "";
        if (reason.isEmpty()) {
            return AuthHelper.error(HttpStatus.BAD_REQUEST, "Vui lòng nhập nhận xét / lý do sai sót trước khi trả lại chỉnh sửa!");
        }
        r.setStatus("Yêu cầu chỉnh sửa");
        r.setReviewNote(reason);
        recordRepo.save(r);

        return ResponseEntity.ok(Map.of("success", true, "message", "Đã trả lại hồ sơ " + r.getCode() + " yêu cầu chỉnh sửa!"));
    }
}
