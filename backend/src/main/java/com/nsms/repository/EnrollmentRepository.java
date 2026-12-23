package com.nsms.repository;

import com.nsms.domain.Enrollment;
import com.nsms.domain.EnrollmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {
    List<Enrollment> findByStudentId(Long studentId);
    List<Enrollment> findBySchoolClassIdOrderByStudent_LastNameAscStudent_FirstNameAsc(Long schoolClassId);
    List<Enrollment> findByAcademicYearId(Long academicYearId);
    List<Enrollment> findByAcademicYearIdAndStatus(Long academicYearId, EnrollmentStatus status);
    Optional<Enrollment> findByStudentIdAndAcademicYearId(Long studentId, Long academicYearId);
    long countBySchoolClassId(Long schoolClassId);
    long countByAcademicYearId(Long academicYearId);
}
