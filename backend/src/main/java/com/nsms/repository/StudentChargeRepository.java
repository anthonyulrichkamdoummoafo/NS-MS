package com.nsms.repository;

import com.nsms.domain.StudentCharge;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface StudentChargeRepository extends JpaRepository<StudentCharge, Long> {
    List<StudentCharge> findByStudentIdAndAcademicYearId(Long studentId, Long academicYearId);
    List<StudentCharge> findByStudentId(Long studentId);
    List<StudentCharge> findByAcademicYearId(Long academicYearId);
}
