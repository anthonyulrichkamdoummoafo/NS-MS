package com.nsms.repository;

import com.nsms.domain.Subject;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface SubjectRepository extends JpaRepository<Subject, Long> {
    List<Subject> findByActiveTrueOrderByNameAsc();
    List<Subject> findAllByOrderByNameAsc();
    Optional<Subject> findByCode(String code);
    boolean existsByCode(String code);
}
