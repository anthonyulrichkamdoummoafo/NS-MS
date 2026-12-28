package com.nsms.service;

import com.nsms.error.ApiException;
import com.nsms.repository.SchoolClassRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The class fee is the New pupil fee. Pupils marked Old pay the class's Old fee, when one is set. */
@Service
public class OldFeeService {

    public record Pupil(Long id, String studentNumber, String name, boolean old) {}

    public record ClassFees(BigDecimal newFee, BigDecimal oldFee, List<Pupil> pupils) {}

    private final JdbcTemplate jdbc;
    private final FeeService feeService;
    private final SchoolClassRepository classes;

    public OldFeeService(JdbcTemplate jdbc, FeeService feeService, SchoolClassRepository classes) {
        this.jdbc = jdbc;
        this.feeService = feeService;
        this.classes = classes;
    }

    @Transactional(readOnly = true)
    public ClassFees get(Long classId) {
        var schoolClass = classes.findById(classId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Class not found"));
        var pupils = jdbc.query("""
                SELECT s.id, s.student_number, CONCAT(s.first_name, ' ', s.last_name), e.is_old
                FROM enrollment e JOIN student s ON s.id = e.student_id
                WHERE e.school_class_id = ? ORDER BY s.first_name, s.last_name""",
                (rs, i) -> new Pupil(rs.getLong(1), rs.getString(2), rs.getString(3), rs.getBoolean(4)), classId);
        return new ClassFees(feeService.resolveTuitionAmount(schoolClass.getAcademicYear(), schoolClass),
                oldFee(classId), pupils);
    }

    @Transactional
    public ClassFees save(Long classId, BigDecimal oldFee, Set<Long> oldIds) {
        if (oldFee != null && oldFee.signum() < 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "The fee cannot be negative");
        }
        jdbc.update("DELETE FROM class_old_fee WHERE school_class_id = ?", classId);
        if (oldFee != null) {
            jdbc.update("INSERT INTO class_old_fee (school_class_id, amount) VALUES (?, ?)", classId, oldFee);
        }
        for (Pupil p : get(classId).pupils()) {
            markOld(p.id(), classId, oldIds.contains(p.id()));
        }
        apply(classId);
        return get(classId);
    }

    public void markOld(Long studentId, Long classId, boolean old) {
        jdbc.update("UPDATE enrollment SET is_old = ? WHERE student_id = ? AND school_class_id = ?",
                old, studentId, classId);
    }

    /** Sets each pupil's main tuition charge. Extra charges added by hand are left alone. */
    @Transactional
    public void apply(Long classId) {
        ClassFees fees = get(classId);
        for (Pupil p : fees.pupils()) {
            BigDecimal due = p.old() && fees.oldFee() != null ? fees.oldFee() : fees.newFee();
            List<Long> charge = jdbc.queryForList("""
                    SELECT sc.id FROM student_charge sc
                    JOIN fee_category c ON c.id = sc.fee_category_id
                    JOIN school_class cl ON cl.academic_year_id = sc.academic_year_id
                    WHERE cl.id = ? AND sc.student_id = ? AND c.code = 'TUITION'
                    ORDER BY sc.id LIMIT 1""", Long.class, classId, p.id());
            charge.forEach(id -> jdbc.update("UPDATE student_charge SET amount_due = ? WHERE id = ?", due, id));
        }
    }

    private BigDecimal oldFee(Long classId) {
        return jdbc.queryForList("SELECT amount FROM class_old_fee WHERE school_class_id = ?",
                BigDecimal.class, classId).stream().findFirst().orElse(null);
    }
}
