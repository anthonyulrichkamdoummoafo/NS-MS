package com.nsms.service;

import com.nsms.domain.Payment;
import com.nsms.domain.EnrollmentStatus;
import com.nsms.repository.EnrollmentRepository;
import com.nsms.repository.PaymentRepository;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.*;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReportService {

    private static final ZoneId ZONE = ZoneId.of("Africa/Douala");

    public record Line(Instant paidAt, String pupil, String schoolClass, String category,
                       String method, BigDecimal amount) {}

    public record Report(String month, boolean complete, BigDecimal total, int count,
                         Map<String, BigDecimal> byClass, Map<String, BigDecimal> byMethod,
                         List<Line> payments) {}

    public record Ready(String month, Instant readyAt) {}

    private final PaymentRepository payments;
    private final EnrollmentRepository enrollments;
    private final JdbcTemplate jdbc;

    public ReportService(PaymentRepository payments, EnrollmentRepository enrollments, JdbcTemplate jdbc) {
        this.payments = payments;
        this.enrollments = enrollments;
        this.jdbc = jdbc;
    }

    /** Runs at startup and then hourly, so months missed while the PC was off are caught up. */
    @Scheduled(fixedDelay = 3_600_000)
    @Transactional
    public void publishFinishedMonths() {
        var first = payments.findFirstByOrderByPaidAtAsc().orElse(null);
        if (first == null) return;
        YearMonth current = YearMonth.now(ZONE);
        Set<String> done = new HashSet<>(jdbc.queryForList("SELECT report_month FROM monthly_report", String.class));
        for (var m = YearMonth.from(first.getPaidAt().atZone(ZONE)); m.isBefore(current); m = m.plusMonths(1)) {
            if (!done.contains(m.toString())) {
                jdbc.update("INSERT INTO monthly_report (report_month, ready_at) VALUES (?, ?)",
                        m.toString(), Timestamp.from(Instant.now()));
            }
        }
    }

    public List<Ready> ready() {
        return jdbc.query("SELECT report_month, ready_at FROM monthly_report ORDER BY report_month DESC",
                (rs, i) -> new Ready(rs.getString(1), rs.getTimestamp(2).toInstant()));
    }

    @Transactional(readOnly = true)
    public Report report(YearMonth month) {
        Instant from = month.atDay(1).atStartOfDay(ZONE).toInstant();
        Instant to = month.plusMonths(1).atDay(1).atStartOfDay(ZONE).toInstant();
        Map<Long, Map<Long, String>> classes = new HashMap<>();
        Map<String, BigDecimal> byClass = new TreeMap<>();
        Map<String, BigDecimal> byMethod = new TreeMap<>();
        List<Line> lines = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        for (Payment p : payments.findByPaidAtGreaterThanEqualAndPaidAtLessThanOrderByPaidAtAsc(from, to)) {
            var yearClasses = classes.computeIfAbsent(p.getAcademicYear().getId(), id -> {
                Map<Long, String> names = new HashMap<>();
                enrollments.findByAcademicYearIdAndStatus(id, EnrollmentStatus.ACTIVE)
                        .forEach(e -> names.put(e.getStudent().getId(), e.getSchoolClass().getName()));
                return names;
            });
            String cls = yearClasses.getOrDefault(p.getStudent().getId(), "Not assigned");
            String method = p.getMethod() == null ? "Not recorded" : p.getMethod();
            total = total.add(p.getAmount());
            byClass.merge(cls, p.getAmount(), BigDecimal::add);
            byMethod.merge(method, p.getAmount(), BigDecimal::add);
            lines.add(new Line(p.getPaidAt(), p.getStudent().getFirstName() + " " + p.getStudent().getLastName(),
                    cls, p.getFeeCategory().getName(), method, p.getAmount()));
        }
        return new Report(month.toString(), month.isBefore(YearMonth.now(ZONE)), total, lines.size(),
                byClass, byMethod, lines);
    }
}
