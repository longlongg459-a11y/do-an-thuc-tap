package com.tds.digitization.controller;

import com.tds.digitization.model.*;
import com.tds.digitization.repository.*;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.*;

@RestController
@RequestMapping("/api")
public class RecordController {

    private final RecordRepository recordRepo;
    private final CategoryRepository categoryRepo;
    private final DigitizedFileRepository fileRepo;
    private final AuthHelper authHelper;

    public RecordController(RecordRepository recordRepo, CategoryRepository categoryRepo,
                            DigitizedFileRepository fileRepo, AuthHelper authHelper) {
        this.recordRepo = recordRepo;
        this.categoryRepo = categoryRepo;
        this.fileRepo = fileRepo;
        this.authHelper = authHelper;
    }

    @GetMapping("/categories")
    public ResponseEntity<?> listCategories(HttpSession session) {
        if (authHelper.getCurrentUser(session) == null) {
            return AuthHelper.error(HttpStatus.UNAUTHORIZED, "Chưa đăng nhập.");
        }
        return ResponseEntity.ok(Map.of("success", true, "data", categoryRepo.findAll()));
    }

    @GetMapping("/records")
    public ResponseEntity<?> listRecords(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String status,
            HttpSession session) {
        if (authHelper.getCurrentUser(session) == null) {
            return AuthHelper.error(HttpStatus.UNAUTHORIZED, "Chưa đăng nhập.");
        }

        String keyword = q != null ? q.trim().toLowerCase() : "";
        List<Map<String, Object>> result = recordRepo.findAllByOrderByUpdatedAtDesc().stream()
                .filter(r -> keyword.isEmpty()
                        || r.getCode().toLowerCase().contains(keyword)
                        || r.getName().toLowerCase().contains(keyword))
                .filter(r -> categoryId == null || (r.getCategory() != null && r.getCategory().getId().equals(categoryId)))
                .filter(r -> status == null || status.isBlank() || r.getStatus().equalsIgnoreCase(status.trim()))
                .map(this::toDto)
                .toList();

        return ResponseEntity.ok(Map.of("success", true, "data", result));
    }

    @GetMapping("/records/{id}")
    public ResponseEntity<?> getRecord(@PathVariable Long id, HttpSession session) {
        if (authHelper.getCurrentUser(session) == null) {
            return AuthHelper.error(HttpStatus.UNAUTHORIZED, "Chưa đăng nhập.");
        }
        RecordEntity r = recordRepo.findById(id).orElse(null);
        if (r == null) {
            return AuthHelper.error(HttpStatus.NOT_FOUND, "Không tìm thấy hồ sơ.");
        }
        return ResponseEntity.ok(Map.of("success", true, "data", toDto(r)));
    }

    @PostMapping("/records")
    public ResponseEntity<?> createRecord(@RequestBody Map<String, Object> body, HttpSession session) {
        User currentUser = authHelper.getCurrentUser(session);
        if (currentUser == null || (!"STAFF".equals(currentUser.getRole()) && !"ADMIN".equals(currentUser.getRole()))) {
            return AuthHelper.error(HttpStatus.FORBIDDEN, "Chỉ Nhân viên (STAFF) mới có quyền thêm hồ sơ.");
        }

        String code = str(body.get("code")).toUpperCase();
        String name = str(body.get("name"));
        Long categoryId = body.get("categoryId") != null && !str(body.get("categoryId")).isEmpty()
                ? Long.valueOf(str(body.get("categoryId"))) : null;
        String dateStr = str(body.get("digitizedDate"));
        String note = str(body.get("note"));

        if (code.isEmpty() || name.isEmpty() || categoryId == null) {
            return AuthHelper.error(HttpStatus.BAD_REQUEST, "Vui lòng nhập đầy đủ Mã hồ sơ, Tên hồ sơ và Danh mục!");
        }
        if (recordRepo.existsByCodeIgnoreCase(code)) {
            return AuthHelper.error(HttpStatus.CONFLICT, "Mã hồ sơ '" + code + "' đã tồn tại trong hệ thống!");
        }
        Category cat = categoryRepo.findById(categoryId).orElse(null);
        if (cat == null) {
            return AuthHelper.error(HttpStatus.BAD_REQUEST, "Danh mục lưu trữ không hợp lệ!");
        }

        RecordEntity r = new RecordEntity();
        r.setCode(code);
        r.setName(name);
        r.setCategory(cat);
        r.setUser(currentUser);
        r.setDigitizedDate(dateStr.isEmpty() ? LocalDate.now() : LocalDate.parse(dateStr));
        r.setStatus("Đang xử lý");
        r.setNote(note);
        recordRepo.save(r);

        return ResponseEntity.ok(Map.of("success", true, "message", "Thêm mới hồ sơ thành công!", "data", toDto(r)));
    }

    @PutMapping("/records/{id}")
    public ResponseEntity<?> updateRecord(@PathVariable Long id, @RequestBody Map<String, Object> body, HttpSession session) {
        User currentUser = authHelper.getCurrentUser(session);
        if (currentUser == null || (!"STAFF".equals(currentUser.getRole()) && !"ADMIN".equals(currentUser.getRole()))) {
            return AuthHelper.error(HttpStatus.FORBIDDEN, "Không có quyền chỉnh sửa hồ sơ.");
        }
        RecordEntity r = recordRepo.findById(id).orElse(null);
        if (r == null) {
            return AuthHelper.error(HttpStatus.NOT_FOUND, "Không tìm thấy hồ sơ.");
        }

        String code = str(body.get("code")).toUpperCase();
        String name = str(body.get("name"));
        Long categoryId = body.get("categoryId") != null && !str(body.get("categoryId")).isEmpty()
                ? Long.valueOf(str(body.get("categoryId"))) : null;
        String dateStr = str(body.get("digitizedDate"));
        String note = str(body.get("note"));

        if (code.isEmpty() || name.isEmpty() || categoryId == null) {
            return AuthHelper.error(HttpStatus.BAD_REQUEST, "Vui lòng nhập đầy đủ Mã hồ sơ, Tên hồ sơ và Danh mục!");
        }
        if (!r.getCode().equalsIgnoreCase(code) && recordRepo.existsByCodeIgnoreCase(code)) {
            return AuthHelper.error(HttpStatus.CONFLICT, "Mã hồ sơ '" + code + "' đã tồn tại!");
        }
        Category cat = categoryRepo.findById(categoryId).orElse(null);
        if (cat == null) {
            return AuthHelper.error(HttpStatus.BAD_REQUEST, "Danh mục không hợp lệ!");
        }

        r.setCode(code);
        r.setName(name);
        r.setCategory(cat);
        if (!dateStr.isEmpty()) r.setDigitizedDate(LocalDate.parse(dateStr));
        r.setNote(note);
        recordRepo.save(r);

        return ResponseEntity.ok(Map.of("success", true, "message", "Cập nhật hồ sơ thành công!", "data", toDto(r)));
    }

    @DeleteMapping("/records/{id}")
    @Transactional
    public ResponseEntity<?> deleteRecord(@PathVariable Long id, HttpSession session) {
        User currentUser = authHelper.getCurrentUser(session);
        if (currentUser == null || (!"STAFF".equals(currentUser.getRole()) && !"ADMIN".equals(currentUser.getRole()))) {
            return AuthHelper.error(HttpStatus.FORBIDDEN, "Không có quyền xóa hồ sơ.");
        }
        RecordEntity r = recordRepo.findById(id).orElse(null);
        if (r == null) {
            return AuthHelper.error(HttpStatus.NOT_FOUND, "Không tìm thấy hồ sơ.");
        }
        fileRepo.deleteByRecordId(id);
        recordRepo.delete(r);
        return ResponseEntity.ok(Map.of("success", true, "message", "Đã xóa hồ sơ thành công!"));
    }

    public Map<String, Object> toDto(RecordEntity r) {
        List<DigitizedFile> files = fileRepo.findByRecordIdOrderByUploadedAtDesc(r.getId());
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", r.getId());
        m.put("code", r.getCode());
        m.put("name", r.getName());
        m.put("categoryId", r.getCategory() != null ? r.getCategory().getId() : null);
        m.put("categoryName", r.getCategory() != null ? r.getCategory().getName() : "");
        m.put("categoryPrefix", r.getCategory() != null ? r.getCategory().getPrefix() : "");
        m.put("shelfLocation", r.getCategory() != null ? r.getCategory().getShelfLocation() : "");
        m.put("userId", r.getUser() != null ? r.getUser().getId() : null);
        m.put("staffName", r.getUser() != null ? r.getUser().getFullName() : "");
        m.put("digitizedDate", r.getDigitizedDate() != null ? r.getDigitizedDate().toString() : "");
        m.put("status", r.getStatus());
        m.put("note", r.getNote() != null ? r.getNote() : "");
        m.put("reviewNote", r.getReviewNote() != null ? r.getReviewNote() : "");
        m.put("files", files.stream().map(DigitizeController::toFileDto).toList());
        m.put("updatedAt", r.getUpdatedAt());
        return m;
    }

    private String str(Object o) {
        return o == null ? "" : o.toString().trim();
    }
}
