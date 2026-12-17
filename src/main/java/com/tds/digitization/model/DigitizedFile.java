package com.tds.digitization.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "digitized_files")
public class DigitizedFile {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "record_id", nullable = false)
    private RecordEntity record;

    @Column(name = "file_name", nullable = false, length = 255)
    private String fileName;

    @Column(name = "file_path", nullable = false, length = 500)
    private String filePath;

    @Column(name = "file_size", nullable = false, length = 30)
    private String fileSize;

    @Column(name = "resolution_dpi", nullable = false, length = 20)
    private String resolutionDpi;

    @Column(name = "page_count", nullable = false)
    private Integer pageCount = 1;

    @Column(name = "original_condition", nullable = false, length = 100)
    private String originalCondition;

    @Column(name = "uploaded_at", nullable = false)
    private LocalDateTime uploadedAt = LocalDateTime.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public RecordEntity getRecord() { return record; }
    public void setRecord(RecordEntity record) { this.record = record; }
    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }
    public String getFilePath() { return filePath; }
    public void setFilePath(String filePath) { this.filePath = filePath; }
    public String getFileSize() { return fileSize; }
    public void setFileSize(String fileSize) { this.fileSize = fileSize; }
    public String getResolutionDpi() { return resolutionDpi; }
    public void setResolutionDpi(String resolutionDpi) { this.resolutionDpi = resolutionDpi; }
    public Integer getPageCount() { return pageCount; }
    public void setPageCount(Integer pageCount) { this.pageCount = pageCount; }
    public String getOriginalCondition() { return originalCondition; }
    public void setOriginalCondition(String originalCondition) { this.originalCondition = originalCondition; }
    public LocalDateTime getUploadedAt() { return uploadedAt; }
    public void setUploadedAt(LocalDateTime uploadedAt) { this.uploadedAt = uploadedAt; }
}
