package com.nsms.repository;

import com.nsms.domain.SchoolClass;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface SchoolClassRepository extends JpaRepository<SchoolClass, Long> {
    List<SchoolClass> findByAcademicYearIdOrderByNameAsc(Long academicYearId);
}
