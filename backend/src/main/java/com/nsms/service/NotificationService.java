package com.nsms.service;

import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

import com.nsms.domain.Enrollment;
import com.nsms.domain.EnrollmentStatus;
import com.nsms.domain.SchoolClass;
import com.nsms.repository.EnrollmentRepository;
import com.nsms.repository.SchoolClassRepository;
import com.nsms.repository.StudentGuardianRepository;
import com.nsms.web.dto.Dtos.NotificationItem;
import com.nsms.web.dto.Dtos.NotificationsResponse;
import com.nsms.web.dto.Dtos.StudentAccountResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class NotificationService {

    private final EnrollmentRepository enrollmentRepository;
    private final SchoolClassRepository schoolClassRepository;
    private final StudentGuardianRepository studentGuardianRepository;
    private final FeeService feeService;
    private final ReportService reportService;
    private final org.springframework.jdbc.core.JdbcTemplate jdbc;

    public NotificationService(
            EnrollmentRepository enrollmentRepository,
            SchoolClassRepository schoolClassRepository,
            StudentGuardianRepository studentGuardianRepository,
            FeeService feeService,
            ReportService reportService,
            org.springframework.jdbc.core.JdbcTemplate jdbc
    ) {
        this.reportService = reportService;
        this.jdbc = jdbc;
        this.enrollmentRepository = enrollmentRepository;
        this.schoolClassRepository = schoolClassRepository;
        this.studentGuardianRepository = studentGuardianRepository;
        this.feeService = feeService;
    }

    @Transactional(readOnly = true)
    public NotificationsResponse forYear(Long academicYearId, String username, boolean money) {
        List<NotificationItem> items = new ArrayList<>();
        Instant now = Instant.now();

        List<SchoolClass> classes = schoolClassRepository.findByAcademicYearIdOrderByNameAsc(academicYearId);
        for (SchoolClass sc : classes) {
            if (sc.getClassTeacher() == null) {
                items.add(new NotificationItem(
                        "class-teacher-" + sc.getId(),
                        "warning",
                        "No class teacher",
                        sc.getName() + " has no class teacher assigned",
                        "/classes/" + sc.getId(),
                        now
                ));
            }
        }

        List<StudentAccountResponse> accounts = feeService.accountsForYear(academicYearId);
        List<StudentAccountResponse> unpaid = accounts.stream()
                .filter(a -> a.totalBalance() != null && a.totalBalance().compareTo(BigDecimal.ZERO) > 0)
                .sorted(Comparator.comparing(StudentAccountResponse::totalBalance).reversed())
                .toList();
        if (!unpaid.isEmpty()) {
            BigDecimal unpaidTotal = unpaid.stream()
                    .map(StudentAccountResponse::totalBalance)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            items.add(new NotificationItem(
                    "fees-unpaid-" + academicYearId,
                    "alert",
                    unpaid.size() + " unpaid balance" + (unpaid.size() == 1 ? "" : "s"),
                    "Total outstanding: " + unpaidTotal.toPlainString(),
                    "/accounting",
                    now
            ));
            StudentAccountResponse top = unpaid.get(0);
            items.add(new NotificationItem(
                    "fees-top-" + top.studentId(),
                    "info",
                    "Highest balance: " + top.studentName(),
                    top.totalBalance().toPlainString() + " outstanding",
                    "/accounting",
                    now
            ));
        }

        List<Enrollment> enrollments =
                enrollmentRepository.findByAcademicYearIdAndStatus(academicYearId, EnrollmentStatus.ACTIVE);
        long noParent = enrollments.stream()
                .filter(e -> studentGuardianRepository.findByStudentId(e.getStudent().getId()).isEmpty())
                .count();
        if (noParent > 0) {
            items.add(new NotificationItem(
                    "parents-missing-" + academicYearId,
                    "warning",
                    noParent + " pupil" + (noParent == 1 ? "" : "s") + " without parent",
                    "Link a parent contact for fee notices",
                    "/students",
                    now
            ));
        }

        long emptyClasses = classes.stream()
                .filter(sc -> enrollmentRepository.countBySchoolClassId(sc.getId()) == 0)
                .count();
        if (emptyClasses > 0) {
            items.add(new NotificationItem(
                    "classes-empty-" + academicYearId,
                    "info",
                    emptyClasses + " empty class" + (emptyClasses == 1 ? "" : "es"),
                    "No pupils enrolled yet",
                    "/classes",
                    now
            ));
        }

        for (var r : reportService.ready()) {
            String name = YearMonth.parse(r.month())
                    .format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH));
            items.add(new NotificationItem("report-" + r.month(), "info", "Monthly report ready",
                    "The fee report for " + name + " is ready", "/reports?month=" + r.month(), r.readyAt()));
        }
        if (!money) items.removeIf(n -> n.id().startsWith("fees-") || n.id().startsWith("report-"));

        severitySort(items);
        Set<String> seen = new HashSet<>(jdbc.queryForList(
                "SELECT item_key FROM notification_read WHERE username = ?", String.class, username));
        // The key includes the text, so an alert whose figures change shows as new again.
        List<NotificationItem> result = items.stream().map(n -> {
            String key = n.id() + ":" + Integer.toHexString(n.detail().hashCode());
            return new NotificationItem(key, n.severity(), n.title(), n.detail(), n.href(),
                    n.createdAt(), seen.contains(key));
        }).toList();
        return new NotificationsResponse((int) result.stream().filter(n -> !n.read()).count(), result);
    }

    @Transactional
    public void markRead(String username, List<String> keys) {
        for (String key : keys) {
            if (key == null || key.length() > 100) continue;
            jdbc.update("INSERT IGNORE INTO notification_read (username, item_key) VALUES (?, ?)", username, key);
        }
    }

    private static void severitySort(List<NotificationItem> items) {
        items.sort(Comparator
                .comparingInt((NotificationItem n) -> severityRank(n.severity()))
                .thenComparing(NotificationItem::createdAt, Comparator.reverseOrder()));
    }

    private static int severityRank(String severity) {
        return switch (severity == null ? "" : severity) {
            case "alert" -> 0;
            case "warning" -> 1;
            default -> 2;
        };
    }
}
