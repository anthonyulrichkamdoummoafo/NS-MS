package com.nsms.repository;

import com.nsms.domain.FeeCategory;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface FeeCategoryRepository extends JpaRepository<FeeCategory, Long> {
    List<FeeCategory> findByActiveTrueOrderByNameAsc();
    Optional<FeeCategory> findByCode(String code);
}
