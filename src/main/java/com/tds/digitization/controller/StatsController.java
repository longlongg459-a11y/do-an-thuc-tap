package com.tds.digitization.controller;

import com.tds.digitization.model.*;
import com.tds.digitization.repository.*;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/stats")
public class StatsController {

    private final RecordRepository recordRepo;
    private final CategoryRepository categoryRepo;
    private final DigitizedFileRepository fileRepo;
    private final ReportRepository reportRepo;
    private final AuthHelper authHelper;

    public StatsController(RecordRepository recordRepo, CategoryRepository categoryRepo,
                           DigitizedFileRepository fileRepo, ReportRepository reportRepo, AuthHelper authHelper) {
        this.recordRepo = recordRepo;
        this.categoryRepo = categoryRepo;
        this.fileRepo = fileRepo;
        this.reportRepo = reportRepo;
        this.authHelper = authHelper;
    }

    @GetMapping
    public ResponseEntity<?> getStats(HttpSession session) {
        User currentUser = authHelper.getCurrentUser(session);
        if (currentUser == null || (!"MANAGER".equals(currentUser.getRole()) && !"ADMIN".equals(currentUser.getRole()))) {
            return AuthHelper.error(HttpStatus.FORBIDDEN, "Chỉ Quản lý (MANAGER) mới có quyền xem Thống kê & Báo cáo.");
        }

        List<RecordEntity> allRecords = recordRepo.findAll();
        List<Category> categories = categoryRepo.findAll();
        List<DigitizedFile> files = fileRepo.findAll();

        long total = allRecords.size();
        long approved = allRecords.stream().filter(r -> "Đã duyệt & Lưu trữ".equals(r.getStatus())).count();
        long pending = allRecords.stream().filter(r -> "Chờ kiểm duyệt".equals(r.getStatus())).count();
        long processing = allRecords.stream().filter(r -> "Đang xử lý".equals(r.getStatus()) || "Yêu cầu chỉnh sửa".equals(r.getStatus())).count();
        int totalPages = files.stream().mapToInt(f -> f.getPageCount() != null ? f.getPageCount() : 0).sum();

        List<Map<String, Object>> byCategory = categories.stream().map(cat -> {
            long count = allRecords.stream().filter(r -> r.getCategory() != null && r.getCategory().getId().equals(cat.getId())).count();
            long catApproved = allRecords.stream().filter(r -> r.getCategory() != null && r.getCategory().getId().equals(cat.getId()) && "Đã duyệt & Lưu trữ".equals(r.getStatus())).count();
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", cat.getId());
            m.put("prefix", cat.getPrefix());
            m.put("name", cat.getName());
            m.put("shelfLocation", cat.getShelfLocation());
            m.put("total", count);
            m.put("approved", catApproved);
            return m;
        }).toList();

        Map<String, Long> byStatus = new LinkedHashMap<>();
        byStatus.put("Đã duyệt & Lưu trữ", approved);
        byStatus.put("Chờ kiểm duyệt", pending);
        byStatus.put("Đang xử lý", allRecords.stream().filter(r -> "Đang xử lý".equals(r.getStatus())).count());
        byStatus.put("Yêu cầu chỉnh sửa", allRecords.stream().filter(r -> "Yêu cầu chỉnh sửa".equals(r.getStatus())).count());

        List<Map<String, Object>> reports = reportRepo.findAllByOrderByExportedAtDesc().stream().map(rep -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", rep.getId());
            m.put("reportCode", rep.getReportCode());
            m.put("title", rep.getTitle());
            m.put("createdBy", rep.getCreatedBy() != null ? rep.getCreatedBy().getFullName() : "");
            m.put("totalRecords", rep.getTotalRecords());
            m.put("approvedRecords", rep.getApprovedRecords());
            m.put("totalPages", rep.getTotalPages());
            m.put("exportedAt", rep.getExportedAt());
            return m;
        }).toList();

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("totalRecords", total);
        summary.put("approvedRecords", approved);
        summary.put("pendingRecords", pending);
        summary.put("processingRecords", processing);
        summary.put("totalFiles", files.size());
        summary.put("totalPages", totalPages);

        return ResponseEntity.ok(Map.of(
                "success", true,
                "summary", summary,
                "byCategory", byCategory,
                "byStatus", byStatus,
                "reports", reports
        ));
    }

    @PostMapping("/reports")
    public ResponseEntity<?> createReport(@RequestBody(required = false) Map<String, String> body, HttpSession session) {
        User currentUser = authHelper.getCurrentUser(session);
        if (currentUser == null || (!"MANAGER".equals(currentUser.getRole()) && !"ADMIN".equals(currentUser.getRole()))) {
            return AuthHelper.error(HttpStatus.FORBIDDEN, "Không có quyền xuất báo cáo.");
        }

        List<RecordEntity> allRecords = recordRepo.findAll();
        List<DigitizedFile> files = fileRepo.findAll();
        int total = allRecords.size();
        int approved = (int) allRecords.stream().filter(r -> "Đã duyệt & Lưu trữ".equals(r.getStatus())).count();
        int totalPages = files.stream().mapToInt(f -> f.getPageCount() != null ? f.getPageCount() : 0).sum();

        String title = body != null && !body.getOrDefault("title", "").trim().isEmpty()
                ? body.get("title").trim()
                : "Báo cáo tổng hợp tiến độ số hóa hồ sơ TDS";

        Report rep = new Report();
        rep.setReportCode("BC-TDS-" + System.currentTimeMillis() % 1000000);
        rep.setTitle(title);
        rep.setCreatedBy(currentUser);
        rep.setTotalRecords(total);
        rep.setApprovedRecords(approved);
        rep.setTotalPages(totalPages);
        reportRepo.save(rep);

        return ResponseEntity.ok(Map.of("success", true, "message", "Đã lưu lịch sử kết xuất báo cáo PDF!", "reportCode", rep.getReportCode()));
    }
}
