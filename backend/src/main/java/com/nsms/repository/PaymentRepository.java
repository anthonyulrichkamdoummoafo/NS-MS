package com.nsms.repository;

import com.nsms.domain.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.math.BigDecimal;
import java.util.List;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    java.util.Optional<Payment> findFirstByOrderByPaidAtAsc();
    java.util.List<Payment> findByPaidAtGreaterThanEqualAndPaidAtLessThanOrderByPaidAtAsc(
            java.time.Instant from, java.time.Instant to);
    List<Payment> findByStudentIdOrderByPaidAtDesc(Long studentId);
    List<Payment> findByStudentIdAndAcademicYearIdOrderByPaidAtDesc(Long studentId, Long academicYearId);
    List<Payment> findByAcademicYearIdOrderByPaidAtDesc(Long academicYearId);

    @Query("SELECT COALESCE(SUM(p.amount), 0) FROM Payment p WHERE p.student.id = :studentId AND p.academicYear.id = :yearId AND p.feeCategory.id = :catId")
    BigDecimal sumPaid(@Param("studentId") Long studentId, @Param("yearId") Long yearId, @Param("catId") Long catId);

    @Query("SELECT COALESCE(SUM(p.amount), 0) FROM Payment p WHERE p.academicYear.id = :yearId")
    BigDecimal sumPaidForYear(@Param("yearId") Long yearId);
}
