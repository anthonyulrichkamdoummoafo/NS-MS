package com.nsms.repository;

import com.nsms.domain.AssessmentResult;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AssessmentResultRepository extends JpaRepository<AssessmentResult, Long> {
    List<AssessmentResult> findByStudentIdOrderByRecordedAtAsc(Long studentId);
}
