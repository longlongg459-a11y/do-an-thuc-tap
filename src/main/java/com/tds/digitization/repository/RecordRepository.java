package com.tds.digitization.repository;

import com.tds.digitization.model.RecordEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface RecordRepository extends JpaRepository<RecordEntity, Long> {
    boolean existsByCodeIgnoreCase(String code);
    boolean existsByCategoryId(Long categoryId);
    List<RecordEntity> findAllByOrderByUpdatedAtDesc();
    List<RecordEntity> findByStatusOrderByUpdatedAtDesc(String status);
}
