package com.nsms.repository;

import com.nsms.domain.TeachingAssignment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface TeachingAssignmentRepository extends JpaRepository<TeachingAssignment, Long> {
    List<TeachingAssignment> findBySchoolClassIdAndAcademicYearIdAndActiveTrue(Long classId, Long yearId);
    List<TeachingAssignment> findByTeacherId(Long teacherId);
    List<TeachingAssignment> findByTeacherIdAndAcademicYearIdAndActiveTrue(Long teacherId, Long yearId);
    List<TeachingAssignment> findByAcademicYearIdAndActiveTrue(Long yearId);
    List<TeachingAssignment> findBySchoolClassIdAndActiveTrue(Long classId);
}
