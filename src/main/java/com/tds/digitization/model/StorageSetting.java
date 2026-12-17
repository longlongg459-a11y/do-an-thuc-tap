package com.tds.digitization.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "storage_settings")
public class StorageSetting {
    @Id
    private Long id = 1L;

    @Column(name = "code_pattern", nullable = false, length = 100)
    private String codePattern = "HS-{PREFIX}-{YEAR}-{SEQ}";

    @Column(name = "min_dpi", nullable = false)
    private Integer minDpi = 300;

    @Column(name = "allowed_formats", nullable = false, length = 120)
    private String allowedFormats = "PDF, JPG, PNG, TIFF";

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt = LocalDateTime.now();

    @PreUpdate
    public void preUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getCodePattern() { return codePattern; }
    public void setCodePattern(String codePattern) { this.codePattern = codePattern; }
    public Integer getMinDpi() { return minDpi; }
    public void setMinDpi(Integer minDpi) { this.minDpi = minDpi; }
    public String getAllowedFormats() { return allowedFormats; }
    public void setAllowedFormats(String allowedFormats) { this.allowedFormats = allowedFormats; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
