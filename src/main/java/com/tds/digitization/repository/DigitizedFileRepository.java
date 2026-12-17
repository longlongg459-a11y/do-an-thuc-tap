package com.tds.digitization.repository;

import com.tds.digitization.model.DigitizedFile;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface DigitizedFileRepository extends JpaRepository<DigitizedFile, Long> {
    List<DigitizedFile> findByRecordIdOrderByUploadedAtDesc(Long recordId);
    List<DigitizedFile> findAllByOrderByUploadedAtDesc();
    void deleteByRecordId(Long recordId);
}
