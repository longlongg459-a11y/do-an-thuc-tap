package com.tds.digitization.controller;

import com.tds.digitization.model.*;
import com.tds.digitization.repository.*;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.*;
import java.util.*;

@RestController
@RequestMapping("/api/digitize")
public class DigitizeController {

    private final DigitizedFileRepository fileRepo;
    private final RecordRepository recordRepo;
    private final AuthHelper authHelper;

    @Value("${tds.upload-dir:./uploads}")
    private String uploadDir;

    public DigitizeController(DigitizedFileRepository fileRepo, RecordRepository recordRepo, AuthHelper authHelper) {
        this.fileRepo = fileRepo;
        this.recordRepo = recordRepo;
        this.authHelper = authHelper;
    }

    @GetMapping
    public ResponseEntity<?> listFiles(HttpSession session) {
        if (authHelper.getCurrentUser(session) == null) {
            return AuthHelper.error(HttpStatus.UNAUTHORIZED, "Chưa đăng nhập.");
        }
        List<Map<String, Object>> files = fileRepo.findAllByOrderByUploadedAtDesc().stream()
                .map(DigitizeController::toFileDto)
                .toList();
        return ResponseEntity.ok(Map.of("success", true, "data", files));
    }

    @PostMapping("/upload")
    public ResponseEntity<?> uploadScan(
            @RequestParam("recordId") Long recordId,
            @RequestParam("normalizedName") String normalizedName,
            @RequestParam("resolutionDpi") String resolutionDpi,
            @RequestParam("pageCount") Integer pageCount,
            @RequestParam("originalCondition") String originalCondition,
            @RequestParam("file") MultipartFile file,
            HttpSession session) {
        User currentUser = authHelper.getCurrentUser(session);
        if (currentUser == null || (!"STAFF".equals(currentUser.getRole()) && !"ADMIN".equals(currentUser.getRole()))) {
            return AuthHelper.error(HttpStatus.FORBIDDEN, "Chỉ Nhân viên (STAFF) mới có quyền số hóa & gắn tệp.");
        }
        if (file == null || file.isEmpty()) {
            return AuthHelper.error(HttpStatus.BAD_REQUEST, "Vui lòng chọn tệp bản scan (PDF/JPG/PNG/TIFF)!");
        }
        if (normalizedName == null || normalizedName.trim().isEmpty()) {
            return AuthHelper.error(HttpStatus.BAD_REQUEST, "Vui lòng nhập tên tệp chuẩn hóa!");
        }
        if (pageCount == null || pageCount < 1) {
            return AuthHelper.error(HttpStatus.BAD_REQUEST, "Số trang phải lớn hơn 0!");
        }

        RecordEntity record = recordRepo.findById(recordId).orElse(null);
        if (record == null) {
            return AuthHelper.error(HttpStatus.NOT_FOUND, "Không tìm thấy hồ sơ được chọn!");
        }

        try {
            Path uploadPath = Paths.get(uploadDir);
            Files.createDirectories(uploadPath);

            String origName = file.getOriginalFilename() != null ? file.getOriginalFilename() : "scan.pdf";
            String ext = origName.contains(".") ? origName.substring(origName.lastIndexOf(".")) : ".pdf";
            String cleanBase = normalizedName.trim().replaceAll("[^a-zA-Z0-9._-]", "_");
            String finalFileName = cleanBase.endsWith(ext) ? cleanBase : cleanBase + ext;
            String storedName = System.currentTimeMillis() + "_" + finalFileName;
            Path targetPath = uploadPath.resolve(storedName);
            Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);

            long bytes = file.getSize();
            String humanSize = bytes >= 1024 * 1024
                    ? String.format("%.2f MB", bytes / (1024.0 * 1024.0))
                    : String.format("%.1f KB", Math.max(1, bytes / 1024.0));

            DigitizedFile df = new DigitizedFile();
            df.setRecord(record);
            df.setFileName(finalFileName);
            df.setFilePath(targetPath.toString());
            df.setFileSize(humanSize);
            df.setResolutionDpi(resolutionDpi.trim().isEmpty() ? "300 DPI" : resolutionDpi.trim());
            df.setPageCount(pageCount);
            df.setOriginalCondition(originalCondition.trim().isEmpty() ? "Nguyên vẹn" : originalCondition.trim());
            fileRepo.save(df);

            // Tự động chuyển trạng thái hồ sơ sang Chờ kiểm duyệt (theo UC Quản lý số hóa tài liệu)
            record.setStatus("Chờ kiểm duyệt");
            record.setReviewNote(null);
            recordRepo.save(record);

            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "message", "Đã gắn tệp bản scan & chuyển hồ sơ sang trạng thái Chờ kiểm duyệt!",
                    "data", toFileDto(df)
            ));
        } catch (Exception e) {
            return AuthHelper.error(HttpStatus.INTERNAL_SERVER_ERROR, "Lỗi lưu trữ tệp bản scan: " + e.getMessage());
        }
    }

    @GetMapping("/download/{id}")
    public ResponseEntity<?> download(@PathVariable Long id, HttpSession session) {
        if (authHelper.getCurrentUser(session) == null) {
            return AuthHelper.error(HttpStatus.UNAUTHORIZED, "Chưa đăng nhập.");
        }
        DigitizedFile df = fileRepo.findById(id).orElse(null);
        if (df == null) {
            return AuthHelper.error(HttpStatus.NOT_FOUND, "Không tìm thấy tệp tài liệu.");
        }
        try {
            Path path = Paths.get(df.getFilePath());
            Resource resource = new UrlResource(path.toUri());
            if (!resource.exists()) {
                return AuthHelper.error(HttpStatus.NOT_FOUND, "Tệp vật lý không tồn tại trên máy chủ.");
            }
            return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_OCTET_STREAM)
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + df.getFileName() + "\"")
                    .body(resource);
        } catch (Exception e) {
            return AuthHelper.error(HttpStatus.INTERNAL_SERVER_ERROR, "Lỗi tải tệp.");
        }
    }

    public static Map<String, Object> toFileDto(DigitizedFile df) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", df.getId());
        m.put("recordId", df.getRecord() != null ? df.getRecord().getId() : null);
        m.put("recordCode", df.getRecord() != null ? df.getRecord().getCode() : "");
        m.put("recordName", df.getRecord() != null ? df.getRecord().getName() : "");
        m.put("recordStatus", df.getRecord() != null ? df.getRecord().getStatus() : "");
        m.put("fileName", df.getFileName());
        m.put("fileSize", df.getFileSize());
        m.put("resolutionDpi", df.getResolutionDpi());
        m.put("pageCount", df.getPageCount());
        m.put("originalCondition", df.getOriginalCondition());
        m.put("uploadedAt", df.getUploadedAt());
        return m;
    }
}
