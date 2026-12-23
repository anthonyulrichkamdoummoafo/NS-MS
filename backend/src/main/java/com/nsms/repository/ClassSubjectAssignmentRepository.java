package com.nsms.repository;

import com.nsms.domain.ClassSubjectAssignment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ClassSubjectAssignmentRepository extends JpaRepository<ClassSubjectAssignment, Long> {
    List<ClassSubjectAssignment> findBySchoolClassIdOrderBySubject_NameAsc(Long schoolClassId);
    List<ClassSubjectAssignment> findBySchoolClass_AcademicYear_IdAndActiveTrueOrderBySubject_NameAsc(Long academicYearId);
    List<ClassSubjectAssignment> findBySubjectIdAndActiveTrue(Long subjectId);
    Optional<ClassSubjectAssignment> findBySchoolClassIdAndSubjectId(Long schoolClassId, Long subjectId);
    boolean existsBySchoolClassIdAndSubjectId(Long schoolClassId, Long subjectId);
}
