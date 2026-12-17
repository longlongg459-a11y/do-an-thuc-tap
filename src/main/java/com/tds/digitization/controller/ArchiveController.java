package com.tds.digitization.controller;

import com.tds.digitization.model.*;
import com.tds.digitization.repository.*;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/archive")
public class ArchiveController {

    private final StorageSettingRepository settingRepo;
    private final CategoryRepository categoryRepo;
    private final RecordRepository recordRepo;
    private final RecordController recordController;
    private final AuthHelper authHelper;

    public ArchiveController(StorageSettingRepository settingRepo, CategoryRepository categoryRepo,
                             RecordRepository recordRepo, RecordController recordController, AuthHelper authHelper) {
        this.settingRepo = settingRepo;
        this.categoryRepo = categoryRepo;
        this.recordRepo = recordRepo;
        this.recordController = recordController;
        this.authHelper = authHelper;
    }

    private boolean isManagerOrAdmin(HttpSession session) {
        User u = authHelper.getCurrentUser(session);
        return u != null && ("MANAGER".equals(u.getRole()) || "ADMIN".equals(u.getRole()));
    }

    @GetMapping
    public ResponseEntity<?> getArchiveOverview(HttpSession session) {
        if (!isManagerOrAdmin(session)) {
            return AuthHelper.error(HttpStatus.FORBIDDEN, "Chỉ Quản lý (MANAGER) mới có quyền truy cập Kho lưu trữ.");
        }
        StorageSetting settings = settingRepo.findById(1L).orElse(new StorageSetting());
        List<Category> categories = categoryRepo.findAll();
        List<Map<String, Object>> approvedRecords = recordRepo.findByStatusOrderByUpdatedAtDesc("Đã duyệt & Lưu trữ")
                .stream().map(recordController::toDto).toList();

        return ResponseEntity.ok(Map.of(
                "success", true,
                "settings", settings,
                "categories", categories,
                "approvedRecords", approvedRecords
        ));
    }

    @PutMapping("/settings")
    public ResponseEntity<?> updateSettings(@RequestBody Map<String, Object> body, HttpSession session) {
        if (!isManagerOrAdmin(session)) {
            return AuthHelper.error(HttpStatus.FORBIDDEN, "Không có quyền cấu hình quy chuẩn lưu trữ.");
        }
        String codePattern = body.getOrDefault("codePattern", "").toString().trim();
        Integer minDpi = body.get("minDpi") != null ? Integer.valueOf(body.get("minDpi").toString()) : 300;
        String allowedFormats = body.getOrDefault("allowedFormats", "").toString().trim();

        if (codePattern.isEmpty() || allowedFormats.isEmpty() || minDpi < 72) {
            return AuthHelper.error(HttpStatus.BAD_REQUEST, "Thông số quy chuẩn lưu trữ không hợp lệ!");
        }

        StorageSetting setting = settingRepo.findById(1L).orElse(new StorageSetting());
        setting.setId(1L);
        setting.setCodePattern(codePattern);
        setting.setMinDpi(minDpi);
        setting.setAllowedFormats(allowedFormats);
        settingRepo.save(setting);

        return ResponseEntity.ok(Map.of("success", true, "message", "Đã lưu cấu hình quy chuẩn lưu trữ!", "settings", setting));
    }

    @PostMapping("/categories")
    public ResponseEntity<?> addCategory(@RequestBody Map<String, String> body, HttpSession session) {
        if (!isManagerOrAdmin(session)) {
            return AuthHelper.error(HttpStatus.FORBIDDEN, "Không có quyền quản lý danh mục.");
        }
        String prefix = body.getOrDefault("prefix", "").trim().toUpperCase();
        String name = body.getOrDefault("name", "").trim();
        String shelfLocation = body.getOrDefault("shelfLocation", "").trim();
        String description = body.getOrDefault("description", "").trim();

        if (prefix.isEmpty() || name.isEmpty() || shelfLocation.isEmpty()) {
            return AuthHelper.error(HttpStatus.BAD_REQUEST, "Vui lòng nhập đầy đủ Tiền tố mã, Tên danh mục và Vị trí kệ kho!");
        }
        if (categoryRepo.existsByPrefixIgnoreCase(prefix)) {
            return AuthHelper.error(HttpStatus.CONFLICT, "Tiền tố mã '" + prefix + "' đã tồn tại!");
        }

        Category c = new Category();
        c.setPrefix(prefix);
        c.setName(name);
        c.setShelfLocation(shelfLocation);
        c.setDescription(description);
        categoryRepo.save(c);

        return ResponseEntity.ok(Map.of("success", true, "message", "Thêm danh mục lưu trữ thành công!", "data", c));
    }

    @DeleteMapping("/categories/{id}")
    public ResponseEntity<?> deleteCategory(@PathVariable Long id, HttpSession session) {
        if (!isManagerOrAdmin(session)) {
            return AuthHelper.error(HttpStatus.FORBIDDEN, "Không có quyền xóa danh mục.");
        }
        if (recordRepo.existsByCategoryId(id)) {
            return AuthHelper.error(HttpStatus.CONFLICT, "Danh mục đang có hồ sơ lưu trữ! Không thể xóa để đảm bảo toàn vẹn dữ liệu.");
        }
        Category c = categoryRepo.findById(id).orElse(null);
        if (c == null) {
            return AuthHelper.error(HttpStatus.NOT_FOUND, "Không tìm thấy danh mục.");
        }
        categoryRepo.delete(c);
        return ResponseEntity.ok(Map.of("success", true, "message", "Đã xóa danh mục khỏi hệ thống!"));
    }
}
