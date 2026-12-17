package com.tds.digitization.repository;

import com.tds.digitization.model.Category;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CategoryRepository extends JpaRepository<Category, Long> {
    boolean existsByPrefixIgnoreCase(String prefix);
}
