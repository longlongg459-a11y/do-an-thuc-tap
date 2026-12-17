package com.tds.digitization.config;

import com.tds.digitization.model.*;
import com.tds.digitization.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.List;

@Component
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepo;
    private final CategoryRepository categoryRepo;
    private final RecordRepository recordRepo;
    private final DigitizedFileRepository fileRepo;
    private final StorageSettingRepository settingRepo;
    private final ReportRepository reportRepo;

    @Value("${tds.upload-dir:./uploads}")
    private String uploadDir;

    public DataInitializer(UserRepository userRepo, CategoryRepository categoryRepo,
                           RecordRepository recordRepo, DigitizedFileRepository fileRepo,
                           StorageSettingRepository settingRepo, ReportRepository reportRepo) {
        this.userRepo = userRepo;
        this.categoryRepo = categoryRepo;
        this.recordRepo = recordRepo;
        this.fileRepo = fileRepo;
        this.settingRepo = settingRepo;
        this.reportRepo = reportRepo;
    }

    @Override
    public void run(String... args) throws Exception {
        Path uploadPath = Paths.get(uploadDir);
        Files.createDirectories(uploadPath);

        if (settingRepo.count() == 0) {
            StorageSetting setting = new StorageSetting();
            setting.setId(1L);
            setting.setCodePattern("HS-{PREFIX}-{YEAR}-{SEQ}");
            setting.setMinDpi(300);
            setting.setAllowedFormats("PDF, JPG, PNG, TIFF");
            settingRepo.save(setting);
        }

        if (userRepo.count() == 0) {
            User manager = new User();
            manager.setUsername("manager");
            manager.setPasswordHash("123456");
            manager.setFullName("Nguyễn Văn Minh");
            manager.setEmail("minh.nv@tds.vn");
            manager.setRole("MANAGER");
            manager.setStatus("ACTIVE");
            manager.setDepartment("Ban Giám đốc Lưu trữ");

            User admin = new User();
            admin.setUsername("admin");
            admin.setPasswordHash("123456");
            admin.setFullName("Trần Thị Hương");
            admin.setEmail("huong.tt@tds.vn");
            admin.setRole("ADMIN");
            admin.setStatus("ACTIVE");
            admin.setDepartment("Phòng Quản trị Hệ thống");

            User staff = new User();
            staff.setUsername("staff");
            staff.setPasswordHash("123456");
            staff.setFullName("Lê Hoàng Nam");
            staff.setEmail("nam.lh@tds.vn");
            staff.setRole("STAFF");
            staff.setStatus("ACTIVE");
            staff.setDepartment("Tổ Số hóa & Kiểm duyệt");

            User staff2 = new User();
            staff2.setUsername("staff02");
            staff2.setPasswordHash("123456");
            staff2.setFullName("Phạm Ngọc Lan");
            staff2.setEmail("lan.pn@tds.vn");
            staff2.setRole("STAFF");
            staff2.setStatus("ACTIVE");
            staff2.setDepartment("Tổ Số hóa & Kiểm duyệt");

            userRepo.saveAll(List.of(manager, admin, staff, staff2));
        }

        if (categoryRepo.count() == 0) {
            Category c1 = createCat("HC", "Hành chính", "Kệ A1 - Tầng 2", "Công văn, quyết định, thông báo hành chính");
            Category c2 = createCat("LT", "Lưu trữ", "Kệ B3 - Tầng 1", "Hồ sơ lưu trữ lịch sử, sổ đăng bộ");
            Category c3 = createCat("NS", "Nhân sự", "Kệ C2 - Tầng 2", "Hồ sơ cán bộ, quyết định bổ nhiệm");
            Category c4 = createCat("TC", "Tài chính - Kế toán", "Kệ D1 - Tầng 3", "Chứng từ kế toán, báo cáo quyết toán");
            Category c5 = createCat("HD", "Hợp đồng", "Kệ E2 - Tầng 1", "Hợp đồng kinh tế, biên bản nghiệm thu");
            categoryRepo.saveAll(List.of(c1, c2, c3, c4, c5));
        }

        if (recordRepo.count() == 0) {
            User staff = userRepo.findByUsername("staff").orElseThrow();
            User staff2 = userRepo.findByUsername("staff02").orElse(staff);
            User manager = userRepo.findByUsername("manager").orElse(staff);
            List<Category> cats = categoryRepo.findAll();

            RecordEntity r1 = createRec("HS-HC-2026-001", "Quyết định ban hành quy chế lưu trữ 2026", cats.get(0), staff, LocalDate.now().minusDays(5), "Đã duyệt & Lưu trữ", "Bản gốc đầy đủ dấu đỏ", null);
            RecordEntity r2 = createRec("HS-LT-2026-002", "Sổ đăng ký hồ sơ lưu trữ Quý I/2026", cats.get(1), staff, LocalDate.now().minusDays(3), "Chờ kiểm duyệt", "Đã scan 2 mặt, độ phân giải 300 DPI", null);
            RecordEntity r3 = createRec("HS-NS-2026-003", "Hồ sơ tuyển dụng cán bộ phòng Số hóa", cats.get(2), staff2, LocalDate.now().minusDays(2), "Chờ kiểm duyệt", "Gồm 18 trang văn bản đính kèm", null);
            RecordEntity r4 = createRec("HS-TC-2026-004", "Báo cáo quyết toán ngân sách năm 2025", cats.get(3), staff, LocalDate.now().minusDays(1), "Yêu cầu chỉnh sửa", "Bản scan trang 4 hơi nghiêng lề", "Trang 4 và trang 7 bị mờ chữ, vui lòng scan lại ở mức >= 300 DPI.");
            RecordEntity r5 = createRec("HS-HD-2026-005", "Hợp đồng cung cấp thiết bị máy quét A3", cats.get(4), staff2, LocalDate.now(), "Đang xử lý", "Đang tiếp nhận bản gốc từ phòng Kế hoạch", null);
            RecordEntity r6 = createRec("HS-HC-2026-006", "Biên bản họp giao ban tháng 11/2026", cats.get(0), staff, LocalDate.now().minusDays(7), "Đã duyệt & Lưu trữ", "Đã đối chiếu bản gốc", null);

            recordRepo.saveAll(List.of(r1, r2, r3, r4, r5, r6));

            createSampleFile(uploadPath, r1, "HS-HC-2026-001_QuyetDinhQuyChe.pdf", "2.4 MB", "300 DPI", 12, "Nguyên vẹn");
            createSampleFile(uploadPath, r2, "HS-LT-2026-002_SoDangKyQ1.pdf", "4.8 MB", "300 DPI", 24, "Nguyên vẹn");
            createSampleFile(uploadPath, r3, "HS-NS-2026-003_HoSoTuyenDung.pdf", "3.1 MB", "400 DPI", 18, "Tốt");
            createSampleFile(uploadPath, r4, "HS-TC-2026-004_QuyetToan2025.pdf", "5.6 MB", "200 DPI", 32, "Hơi nhăn góc");
            createSampleFile(uploadPath, r6, "HS-HC-2026-006_BienBanGiaoBan.pdf", "1.5 MB", "300 DPI", 8, "Nguyên vẹn");

            Report rep = new Report();
            rep.setReportCode("BC-TDS-2026-001");
            rep.setTitle("Báo cáo tiến độ số hóa hồ sơ tháng 12/2026");
            rep.setCreatedBy(manager);
            rep.setTotalRecords(6);
            rep.setApprovedRecords(2);
            rep.setTotalPages(94);
            reportRepo.save(rep);
        }
    }

    private Category createCat(String prefix, String name, String shelf, String desc) {
        Category c = new Category();
        c.setPrefix(prefix);
        c.setName(name);
        c.setShelfLocation(shelf);
        c.setDescription(desc);
        return c;
    }

    private RecordEntity createRec(String code, String name, Category cat, User user, LocalDate date, String status, String note, String reviewNote) {
        RecordEntity r = new RecordEntity();
        r.setCode(code);
        r.setName(name);
        r.setCategory(cat);
        r.setUser(user);
        r.setDigitizedDate(date);
        r.setStatus(status);
        r.setNote(note);
        r.setReviewNote(reviewNote);
        return r;
    }

    private void createSampleFile(Path uploadPath, RecordEntity record, String fileName, String size, String dpi, int pages, String condition) throws Exception {
        Path filePath = uploadPath.resolve(fileName);
        if (!Files.exists(filePath)) {
            String content = "%PDF-1.4\n% TDS Sample Digitized Document\n" +
                    "Record Code: " + record.getCode() + "\n" +
                    "Record Name: " + record.getName() + "\n" +
                    "Resolution: " + dpi + " | Pages: " + pages + "\n";
            Files.write(filePath, content.getBytes(StandardCharsets.UTF_8));
        }
        DigitizedFile df = new DigitizedFile();
        df.setRecord(record);
        df.setFileName(fileName);
        df.setFilePath(filePath.toString());
        df.setFileSize(size);
        df.setResolutionDpi(dpi);
        df.setPageCount(pages);
        df.setOriginalCondition(condition);
        fileRepo.save(df);
    }
}
