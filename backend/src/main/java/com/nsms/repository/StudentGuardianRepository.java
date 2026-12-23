package com.nsms.repository;

import com.nsms.domain.StudentGuardian;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface StudentGuardianRepository extends JpaRepository<StudentGuardian, Long> {
    List<StudentGuardian> findByStudentId(Long studentId);
    List<StudentGuardian> findByParentId(Long parentId);
    long countByStudentId(Long studentId);
    void deleteByStudentId(Long studentId);
}
