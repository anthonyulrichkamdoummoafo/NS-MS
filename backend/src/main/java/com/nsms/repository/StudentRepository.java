package com.nsms.repository;

import com.nsms.domain.Student;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface StudentRepository extends JpaRepository<Student, Long> {
    Optional<Student> findByStudentNumber(String studentNumber);

    @Query("""
        SELECT DISTINCT s FROM Student s
        JOIN Enrollment e ON e.student = s
        WHERE (:academicYearId IS NULL OR e.academicYear.id = :academicYearId)
          AND (:classId IS NULL OR e.schoolClass.id = :classId)
          AND (
            :q IS NULL OR :q = '' OR
            LOWER(s.firstName) LIKE LOWER(CONCAT('%', :q, '%')) OR
            LOWER(s.lastName) LIKE LOWER(CONCAT('%', :q, '%')) OR
            LOWER(s.studentNumber) LIKE LOWER(CONCAT('%', :q, '%'))
          )
        ORDER BY s.lastName, s.firstName
        """)
    List<Student> search(
            @Param("academicYearId") Long academicYearId,
            @Param("classId") Long classId,
            @Param("q") String q
    );
}
