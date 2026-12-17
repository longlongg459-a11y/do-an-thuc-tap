package com.tds.digitization.repository;

import com.tds.digitization.model.StorageSetting;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StorageSettingRepository extends JpaRepository<StorageSetting, Long> {
}
