package com.nsms.service;

import com.nsms.domain.*;
import com.nsms.error.ApiException;
import com.nsms.repository.*;
import com.nsms.web.dto.Dtos.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.List;

@Service
public class FeeService {

    private final FeeCategoryRepository feeCategoryRepository;
    private final FeeStructureRepository feeStructureRepository;
    private final StudentChargeRepository studentChargeRepository;
    private final PaymentRepository paymentRepository;
    private final StudentRepository studentRepository;
    private final AcademicYearRepository academicYearRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final SchoolClassRepository schoolClassRepository;

    public FeeService(
            FeeCategoryRepository feeCategoryRepository,
            FeeStructureRepository feeStructureRepository,
            StudentChargeRepository studentChargeRepository,
            PaymentRepository paymentRepository,
            StudentRepository studentRepository,
            AcademicYearRepository academicYearRepository,
            EnrollmentRepository enrollmentRepository,
            SchoolClassRepository schoolClassRepository
    ) {
        this.feeCategoryRepository = feeCategoryRepository;
        this.feeStructureRepository = feeStructureRepository;
        this.studentChargeRepository = studentChargeRepository;
        this.paymentRepository = paymentRepository;
        this.studentRepository = studentRepository;
        this.academicYearRepository = academicYearRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.schoolClassRepository = schoolClassRepository;
    }

    @Transactional(readOnly = true)
    public List<FeeCategoryResponse> categories() {
        return feeCategoryRepository.findByActiveTrueOrderByNameAsc().stream()
                .map(c -> new FeeCategoryResponse(c.getId(), c.getCode(), c.getName(), c.getDescription(), c.isActive()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<FeeStructureResponse> structures(Long yearId) {
        return feeStructureRepository.findByAcademicYearId(yearId).stream()
                .map(this::toStructure)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<FeeStructureResponse> structuresForClass(Long yearId, Long schoolClassId) {
        return feeStructureRepository.findByAcademicYearIdAndSchoolClassId(yearId, schoolClassId).stream()
                .map(this::toStructure)
                .toList();
    }

    @Transactional
    public FeeStructureResponse upsertClassFee(ClassFeeUpsertRequest request) {
        AcademicYear year = academicYearRepository.findById(request.academicYearId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Academic year not found"));
        SchoolClass schoolClass = schoolClassRepository.findById(request.schoolClassId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Class not found"));
        if (!schoolClass.getAcademicYear().getId().equals(year.getId())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Class does not belong to that academic year");
        }
        FeeCategory category;
        if (request.feeCategoryId() != null) {
            category = feeCategoryRepository.findById(request.feeCategoryId())
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Fee category not found"));
        } else {
            category = feeCategoryRepository.findByCode("TUITION")
                    .orElseThrow(() -> new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "TUITION category missing"));
        }

        FeeStructure structure = feeStructureRepository
                .findFirstByAcademicYearIdAndSchoolClassIdAndFeeCategoryId(
                        year.getId(), schoolClass.getId(), category.getId())
                .orElseGet(FeeStructure::new);

        structure.setAcademicYear(year);
        structure.setSchoolClass(schoolClass);
        structure.setGradeLevel(schoolClass.getGradeLevel());
        structure.setFeeCategory(category);
        structure.setAmount(request.amount());
        structure.setCurrency("XAF");
        String label = request.label() != null && !request.label().isBlank()
                ? request.label().trim()
                : schoolClass.getName() + " school fees " + year.getCode();
        structure.setLabel(label);
        structure = feeStructureRepository.save(structure);

        boolean apply = request.applyToPupils() == null || request.applyToPupils();
        if (apply && "TUITION".equals(category.getCode())) {
            applyTuitionToClass(schoolClass, year, category, request.amount(), label);
        }

        return toStructure(structure);
    }

    @Transactional
    public void ensureTuitionCharge(Student student, AcademicYear year, SchoolClass schoolClass) {
        FeeCategory tuition = feeCategoryRepository.findByCode("TUITION")
                .orElseThrow(() -> new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "TUITION category missing"));
        boolean exists = studentChargeRepository.findByStudentIdAndAcademicYearId(student.getId(), year.getId())
                .stream().anyMatch(c -> c.getFeeCategory().getId().equals(tuition.getId()));
        if (exists) return;

        BigDecimal amount = resolveTuitionAmount(year, schoolClass);
        StudentCharge charge = new StudentCharge();
        charge.setStudent(student);
        charge.setAcademicYear(year);
        charge.setFeeCategory(tuition);
        charge.setLabel(schoolClass.getName() + " school fees " + year.getCode());
        charge.setAmountDue(amount);
        charge.setCurrency("XAF");
        studentChargeRepository.save(charge);
    }

    @Transactional
    public StudentCharge addCharge(Long studentId, Long yearId, Long categoryId, String label, BigDecimal amount) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Student not found"));
        AcademicYear year = academicYearRepository.findById(yearId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Academic year not found"));
        FeeCategory cat = feeCategoryRepository.findById(categoryId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Fee category not found"));
        StudentCharge charge = new StudentCharge();
        charge.setStudent(student);
        charge.setAcademicYear(year);
        charge.setFeeCategory(cat);
        charge.setLabel(label != null ? label : cat.getName());
        charge.setAmountDue(amount);
        return studentChargeRepository.save(charge);
    }

    @Transactional
    public PaymentResponse recordPayment(PaymentRequest request, String recordedBy) {
        Student student = studentRepository.findById(request.studentId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Student not found"));
        AcademicYear year = academicYearRepository.findById(request.academicYearId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Academic year not found"));
        FeeCategory cat = feeCategoryRepository.findById(request.feeCategoryId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Fee category not found"));
        Payment payment = new Payment();
        payment.setStudent(student);
        payment.setAcademicYear(year);
        payment.setFeeCategory(cat);
        payment.setAmount(request.amount());
        payment.setMethod(request.method());
        payment.setNote(request.note());
        payment.setRecordedBy(recordedBy);
        payment.setRequestKey(request.requestKey());
        payment = paymentRepository.save(payment);
        return toPayment(payment);
    }

    @Transactional(readOnly = true)
    public StudentAccountResponse account(Long studentId, Long yearId) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Student not found"));
        AcademicYear year = academicYearRepository.findById(yearId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Academic year not found"));
        List<StudentCharge> charges = studentChargeRepository.findByStudentIdAndAcademicYearId(studentId, yearId);
        List<ChargeLine> lines = new ArrayList<>();
        BigDecimal totalDue = BigDecimal.ZERO;
        BigDecimal totalPaid = BigDecimal.ZERO;
        // Money paid in a category is spread over its charges, never counted once per charge.
        Map<Long, BigDecimal> unallocated = new HashMap<>();
        Map<Long, Long> chargesLeft = new HashMap<>();
        charges.forEach(c -> chargesLeft.merge(c.getFeeCategory().getId(), 1L, Long::sum));
        for (StudentCharge charge : charges) {
            Long categoryId = charge.getFeeCategory().getId();
            BigDecimal available = unallocated.computeIfAbsent(categoryId,
                    id -> paymentRepository.sumPaid(studentId, yearId, id));
            boolean lastOfCategory = chargesLeft.merge(categoryId, -1L, Long::sum) == 0;
            BigDecimal paid = lastOfCategory ? available : available.min(charge.getAmountDue());
            unallocated.put(categoryId, available.subtract(paid));
            BigDecimal balance = charge.getAmountDue().subtract(paid);
            totalDue = totalDue.add(charge.getAmountDue());
            totalPaid = totalPaid.add(paid);
            lines.add(new ChargeLine(
                    charge.getId(), charge.getFeeCategory().getId(), charge.getFeeCategory().getCode(),
                    charge.getFeeCategory().getName(), charge.getLabel(), charge.getAmountDue(),
                    paid, balance, charge.getCurrency()));
        }
        List<PaymentResponse> payments = paymentRepository
                .findByStudentIdAndAcademicYearIdOrderByPaidAtDesc(studentId, yearId)
                .stream().map(this::toPayment).toList();
        Enrollment enrollment = enrollmentRepository
                .findByStudentIdAndAcademicYearId(studentId, yearId)
                .orElse(null);
        Long classId = enrollment != null ? enrollment.getSchoolClass().getId() : null;
        String className = enrollment != null ? enrollment.getSchoolClass().getName() : null;
        return new StudentAccountResponse(
                student.getId(), student.getStudentNumber(),
                student.getLastName() + " " + student.getFirstName(),
                classId, className,
                year.getId(), year.getCode(),
                totalDue, totalPaid, totalDue.subtract(totalPaid),
                lines, payments);
    }

    @Transactional(readOnly = true)
    public List<StudentAccountResponse> accountsForYear(Long yearId) {
        return studentChargeRepository.findByAcademicYearId(yearId).stream()
                .map(StudentCharge::getStudent)
                .map(Student::getId)
                .distinct()
                .map(id -> account(id, yearId))
                .toList();
    }

    private void applyTuitionToClass(
            SchoolClass schoolClass,
            AcademicYear year,
            FeeCategory tuition,
            BigDecimal amount,
            String label
    ) {
        List<Enrollment> enrollments = enrollmentRepository
                .findBySchoolClassIdOrderByStudent_LastNameAscStudent_FirstNameAsc(schoolClass.getId());
        for (Enrollment enrollment : enrollments) {
            if (enrollment.getStatus() != EnrollmentStatus.ACTIVE) continue;
            if (!enrollment.getAcademicYear().getId().equals(year.getId())) continue;
            Student student = enrollment.getStudent();
            StudentCharge existing = studentChargeRepository
                    .findByStudentIdAndAcademicYearId(student.getId(), year.getId())
                    .stream()
                    .filter(c -> c.getFeeCategory().getId().equals(tuition.getId()))
                    .findFirst()
                    .orElse(null);
            if (existing == null) {
                StudentCharge charge = new StudentCharge();
                charge.setStudent(student);
                charge.setAcademicYear(year);
                charge.setFeeCategory(tuition);
                charge.setLabel(label);
                charge.setAmountDue(amount);
                charge.setCurrency("XAF");
                studentChargeRepository.save(charge);
            } else {
                existing.setAmountDue(amount);
                existing.setLabel(label);
                studentChargeRepository.save(existing);
            }
        }
    }

    public BigDecimal resolveTuitionAmount(AcademicYear year, SchoolClass schoolClass) {
        return feeStructureRepository
                .findFirstByAcademicYearIdAndFeeCategory_CodeAndSchoolClassId(
                        year.getId(), "TUITION", schoolClass.getId())
                .map(FeeStructure::getAmount)
                .or(() -> feeStructureRepository
                        .findFirstByAcademicYearIdAndFeeCategory_CodeAndGradeLevelId(
                                year.getId(), "TUITION", schoolClass.getGradeLevel().getId())
                        .map(FeeStructure::getAmount))
                .orElse(new BigDecimal("80000"));
    }

    private FeeStructureResponse toStructure(FeeStructure fs) {
        return new FeeStructureResponse(
                fs.getId(),
                fs.getFeeCategory().getId(),
                fs.getFeeCategory().getCode(),
                fs.getFeeCategory().getName(),
                fs.getAcademicYear().getId(),
                fs.getGradeLevel() != null ? fs.getGradeLevel().getId() : null,
                fs.getGradeLevel() != null ? fs.getGradeLevel().getName() : null,
                fs.getSchoolClass() != null ? fs.getSchoolClass().getId() : null,
                fs.getSchoolClass() != null ? fs.getSchoolClass().getName() : null,
                fs.getAmount(),
                fs.getCurrency(),
                fs.getLabel()
        );
    }

    /** The payment already saved under this one-time key, if the request is a repeat. */
    @Transactional(readOnly = true)
    public java.util.Optional<PaymentResponse> repeatOf(PaymentRequest request) {
        return paymentRepository.findByRequestKey(request.requestKey()).map(p -> {
            if (!p.getStudent().getId().equals(request.studentId())
                    || !p.getAcademicYear().getId().equals(request.academicYearId())
                    || !p.getFeeCategory().getId().equals(request.feeCategoryId())
                    || p.getAmount().compareTo(request.amount().setScale(2, java.math.RoundingMode.HALF_UP)) != 0) {
                throw new ApiException(HttpStatus.CONFLICT,
                        "This request was already used for another payment. Check the payment history.");
            }
            return toPayment(p);
        });
    }

    /** What is still owed in one fee category. Negative means the pupil has credit. */
    @Transactional(readOnly = true)
    public BigDecimal balance(Long studentId, Long yearId, Long categoryId) {
        BigDecimal due = studentChargeRepository.findByStudentIdAndAcademicYearId(studentId, yearId).stream()
                .filter(c -> c.getFeeCategory().getId().equals(categoryId))
                .map(StudentCharge::getAmountDue)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return due.subtract(paymentRepository.sumPaid(studentId, yearId, categoryId));
    }

    /** Keeps the record, and leaves it out of every total. */
    @Transactional
    public PaymentResponse cancel(Long paymentId, String reason, String by) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Payment not found"));
        if (payment.getCancelledAt() != null) {
            throw new ApiException(HttpStatus.CONFLICT, "This payment is already cancelled");
        }
        payment.cancel(by, reason.trim());
        return toPayment(payment);
    }

    private PaymentResponse toPayment(Payment p) {
        return new PaymentResponse(
                p.getId(), p.getStudent().getId(),
                p.getStudent().getLastName() + " " + p.getStudent().getFirstName(),
                p.getStudent().getStudentNumber(),
                p.getAcademicYear().getId(), p.getFeeCategory().getId(), p.getFeeCategory().getName(),
                p.getAmount(), p.getCurrency(), p.getPaidAt(), p.getMethod(), p.getNote(),
                p.getCancelledAt(), p.getCancelledBy(), p.getCancelReason());
    }
}
