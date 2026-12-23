package com.nsms.service;

import com.nsms.domain.AcademicYear;
import com.nsms.domain.FeeCategory;
import com.nsms.domain.Payment;
import com.nsms.domain.SchoolClass;
import com.nsms.domain.StudentCharge;
import com.nsms.repository.*;
import com.nsms.web.dto.Dtos.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class DashboardService {

    private final StudentRepository studentRepository;
    private final TeacherRepository teacherRepository;
    private final ParentGuardianRepository parentRepository;
    private final SchoolClassRepository schoolClassRepository;
    private final SubjectRepository subjectRepository;
    private final AcademicYearRepository academicYearRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final StudentChargeRepository studentChargeRepository;
    private final PaymentRepository paymentRepository;
    private final FeeCategoryRepository feeCategoryRepository;

    public DashboardService(
            StudentRepository studentRepository,
            TeacherRepository teacherRepository,
            ParentGuardianRepository parentRepository,
            SchoolClassRepository schoolClassRepository,
            SubjectRepository subjectRepository,
            AcademicYearRepository academicYearRepository,
            EnrollmentRepository enrollmentRepository,
            StudentChargeRepository studentChargeRepository,
            PaymentRepository paymentRepository,
            FeeCategoryRepository feeCategoryRepository
    ) {
        this.studentRepository = studentRepository;
        this.teacherRepository = teacherRepository;
        this.parentRepository = parentRepository;
        this.schoolClassRepository = schoolClassRepository;
        this.subjectRepository = subjectRepository;
        this.academicYearRepository = academicYearRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.studentChargeRepository = studentChargeRepository;
        this.paymentRepository = paymentRepository;
        this.feeCategoryRepository = feeCategoryRepository;
    }

    @Transactional(readOnly = true)
    public DashboardStats stats() {
        AcademicYear year = academicYearRepository.findByActiveTrue().orElse(null);
        Long yearId = year != null ? year.getId() : null;
        String yearCode = year != null ? year.getCode() : null;

        List<NamedCount> perClass = new ArrayList<>();
        long seatsCapacity = 0;
        long seatsUsed = 0;
        if (yearId != null) {
            for (SchoolClass c : schoolClassRepository.findByAcademicYearIdOrderByNameAsc(yearId)) {
                long count = enrollmentRepository.countBySchoolClassId(c.getId());
                perClass.add(new NamedCount(c.getName(), count));
                seatsUsed += count;
                if (c.getCapacity() != null) seatsCapacity += c.getCapacity();
            }
        }

        BigDecimal due = BigDecimal.ZERO;
        BigDecimal paid = BigDecimal.ZERO;
        List<NamedAmount> byCategory = new ArrayList<>();
        List<NamedAmount> topClassesByBalance = new ArrayList<>();
        long unpaidPupils = 0;
        List<RecentPayment> recentPayments = List.of();

        if (yearId != null) {
            List<StudentCharge> charges = studentChargeRepository.findByAcademicYearId(yearId);
            due = charges.stream().map(StudentCharge::getAmountDue).reduce(BigDecimal.ZERO, BigDecimal::add);
            paid = paymentRepository.sumPaidForYear(yearId);
            for (FeeCategory cat : feeCategoryRepository.findByActiveTrueOrderByNameAsc()) {
                BigDecimal catPaid = paymentRepository.findByAcademicYearIdOrderByPaidAtDesc(yearId).stream()
                        .filter(p -> p.getFeeCategory().getId().equals(cat.getId()))
                        .map(Payment::getAmount)
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
                byCategory.add(new NamedAmount(cat.getName(), catPaid));
            }

            Map<Long, BigDecimal> dueByStudent = new HashMap<>();
            Map<Long, BigDecimal> paidByStudent = new HashMap<>();
            Map<Long, String> classByStudent = new HashMap<>();
            Map<String, BigDecimal> balanceByClass = new HashMap<>();

            for (StudentCharge charge : charges) {
                Long sid = charge.getStudent().getId();
                dueByStudent.merge(sid, charge.getAmountDue(), BigDecimal::add);
                enrollmentRepository.findByStudentIdAndAcademicYearId(sid, yearId).ifPresent(e ->
                        classByStudent.put(sid, e.getSchoolClass().getName()));
            }
            for (Payment p : paymentRepository.findByAcademicYearIdOrderByPaidAtDesc(yearId)) {
                paidByStudent.merge(p.getStudent().getId(), p.getAmount(), BigDecimal::add);
            }
            Set<Long> unpaid = new HashSet<>();
            for (Map.Entry<Long, BigDecimal> e : dueByStudent.entrySet()) {
                BigDecimal studentPaid = paidByStudent.getOrDefault(e.getKey(), BigDecimal.ZERO);
                BigDecimal balance = e.getValue().subtract(studentPaid);
                if (balance.compareTo(BigDecimal.ZERO) > 0) {
                    unpaid.add(e.getKey());
                    String className = classByStudent.getOrDefault(e.getKey(), "Unassigned");
                    balanceByClass.merge(className, balance, BigDecimal::add);
                }
            }
            unpaidPupils = unpaid.size();
            topClassesByBalance = balanceByClass.entrySet().stream()
                    .sorted(Map.Entry.<String, BigDecimal>comparingByValue().reversed())
                    .limit(6)
                    .map(e -> new NamedAmount(e.getKey(), e.getValue()))
                    .toList();

            recentPayments = paymentRepository.findByAcademicYearIdOrderByPaidAtDesc(yearId).stream()
                    .limit(8)
                    .map(p -> new RecentPayment(
                            p.getId(),
                            p.getStudent().getLastName() + " " + p.getStudent().getFirstName(),
                            p.getStudent().getStudentNumber(),
                            p.getFeeCategory().getName(),
                            p.getAmount(),
                            p.getCurrency(),
                            p.getPaidAt(),
                            p.getMethod()))
                    .toList();
        }

        BigDecimal collectionPercent = BigDecimal.ZERO;
        if (due.compareTo(BigDecimal.ZERO) > 0) {
            collectionPercent = paid.multiply(BigDecimal.valueOf(100))
                    .divide(due, 1, RoundingMode.HALF_UP);
        }

        long classCount = yearId != null
                ? schoolClassRepository.findByAcademicYearIdOrderByNameAsc(yearId).size()
                : schoolClassRepository.count();
        long studentCount = yearId != null
                ? enrollmentRepository.countByAcademicYearId(yearId)
                : studentRepository.count();

        return new DashboardStats(
                studentCount,
                teacherRepository.count(),
                parentRepository.count(),
                classCount,
                subjectRepository.count(),
                due, paid, due.subtract(paid),
                perClass, byCategory,
                yearCode,
                seatsCapacity,
                seatsUsed,
                collectionPercent,
                unpaidPupils,
                recentPayments,
                topClassesByBalance
        );
    }
}
