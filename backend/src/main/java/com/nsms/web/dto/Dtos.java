package com.nsms.web.dto;

import com.nsms.domain.EnrollmentStatus;
import com.nsms.domain.Gender;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class Dtos {
    private Dtos() {}

    public record PasswordChangeRequest(
            @NotBlank String currentPassword,
            @NotBlank @jakarta.validation.constraints.Size(min = 10, max = 72,
                    message = "New password must be 10 to 72 characters") String newPassword) {}

    public record LoginRequest(@NotBlank String username, @NotBlank String password) {}
    public record LoginResponse(String token, String username, List<String> roles, String theme, String avatarUrl, String displayName) {}

    public record AcademicYearRequest(
            @NotBlank String code, @NotNull Integer startYear, @NotNull Integer endYear,
            @NotBlank String label, LocalDate startDate, LocalDate endDate, boolean active) {}
    public record AcademicYearResponse(
            Long id, String code, Integer startYear, Integer endYear,
            String label, LocalDate startDate, LocalDate endDate, boolean active) {}
    public record GradeLevelResponse(Long id, String code, String name, int sortOrder) {}
    public record SchoolClassRequest(
            @NotBlank String name, @NotNull Long academicYearId, @NotNull Long gradeLevelId,
            Integer capacity, Long classTeacherId) {}
    public record SchoolClassResponse(
            Long id, String name, Long academicYearId, String academicYearCode,
            Long gradeLevelId, String gradeLevelName, Integer capacity, Long studentCount,
            Long classTeacherId, String classTeacherName, String classTeacherNumber) {}
    public record ClassStudentSummary(
            Long id, String studentNumber, String firstName, String lastName, Gender gender) {}
    public record ClassDetailResponse(
            SchoolClassResponse schoolClass,
            List<ClassStudentSummary> students,
            List<ClassSubjectResponse> subjects) {}
    public record SubjectRequest(@NotBlank String code, @NotBlank String name, String description, Boolean active) {}
    public record SubjectClassAssignment(Long schoolClassId, String schoolClassName, BigDecimal coefficient) {}
    public record SubjectResponse(
            Long id, String code, String name, String description, boolean active,
            List<SubjectClassAssignment> assignments) {}
    public record ClassSubjectRequest(
            @NotNull Long subjectId,
            @NotNull @DecimalMin("0.01") @Digits(integer = 2, fraction = 2) BigDecimal coefficient) {}
    public record ClassSubjectCoefficientRequest(
            @NotNull @DecimalMin("0.01") @Digits(integer = 2, fraction = 2) BigDecimal coefficient) {}
    public record ClassSubjectResponse(
            Long id, Long schoolClassId, Long subjectId, String subjectCode,
            String subjectName, BigDecimal coefficient, boolean active) {}

    public record ParentInput(
            Long id,
            String firstName,
            String lastName,
            String email,
            String phone,
            String relationship,
            Boolean primaryContact,
            Boolean financiallyResponsible) {}

    public record StudentCreateRequest(
            @NotBlank String firstName,
            @NotBlank String lastName,
            LocalDate dateOfBirth,
            Gender gender,
            @NotNull Long academicYearId,
            @NotNull Long schoolClassId,
            @Size(max = 2, message = "A pupil can have at most 2 parents")
            List<@Valid ParentInput> parents) {}

    public record StudentUpdateRequest(
            @NotBlank String firstName,
            @NotBlank String lastName,
            LocalDate dateOfBirth,
            Gender gender,
            Long schoolClassId,
            @Size(max = 2, message = "A pupil can have at most 2 parents")
            List<@Valid ParentInput> parents) {}

    public record ParentLinkResponse(
            Long id, String parentNumber, String firstName, String lastName,
            String email, String phone, String relationship,
            boolean primaryContact, boolean financiallyResponsible) {}

    public record ParentResponse(
            Long id, String parentNumber, String firstName, String lastName,
            String email, String phone, String relationship, Instant createdAt,
            int childCount) {}

    public record ParentCreateRequest(
            @NotBlank String firstName,
            @NotBlank String lastName,
            String email,
            String phone,
            String relationship,
            @NotNull Long academicYearId) {}

    public record ParentUpdateRequest(
            @NotBlank String firstName,
            @NotBlank String lastName,
            String email,
            String phone,
            String relationship) {}

    public record ParentChildInfo(
            Long studentId, String studentNumber, String firstName, String lastName,
            LocalDate dateOfBirth, Gender gender,
            String currentClassName, String currentYearCode,
            String relationship, boolean primaryContact) {}

    public record ParentDetailResponse(
            ParentResponse parent,
            List<ParentChildInfo> children) {}

    public record EnrollmentResponse(
            Long id, Long schoolClassId, String schoolClassName,
            Long academicYearId, String academicYearCode,
            EnrollmentStatus status, Instant enrolledAt) {}

    public record StudentResponse(
            Long id, String studentNumber, String firstName, String lastName,
            LocalDate dateOfBirth, Gender gender, Instant createdAt,
            List<EnrollmentResponse> enrollments,
            List<ParentLinkResponse> parents) {}

    public record TeacherRequest(
            @NotBlank String firstName, @NotBlank String lastName,
            String email, String phone, Boolean active, @NotNull Long academicYearId) {}
    public record TeacherResponse(
            Long id, String teacherNumber, String firstName, String lastName,
            String email, String phone, boolean active,
            List<String> classNames) {}

    public record TeacherDetailResponse(
            TeacherResponse teacher,
            List<TeachingAssignmentResponse> assignments,
            List<SchoolClassResponse> homeroomClasses) {}

    public record TeachingAssignmentRequest(
            @NotNull Long teacherId, @NotNull Long schoolClassId,
            @NotNull Long subjectId, @NotNull Long academicYearId) {}
    public record TeachingAssignmentResponse(
            Long id, Long teacherId, String teacherName, String teacherNumber,
            Long schoolClassId, String className, Long subjectId, String subjectName,
            Long academicYearId, String academicYearCode, boolean active) {}

    public record FeeCategoryResponse(Long id, String code, String name, String description, boolean active) {}
    public record FeeStructureResponse(
            Long id, Long feeCategoryId, String feeCategoryCode, String feeCategoryName,
            Long academicYearId, Long gradeLevelId, String gradeLevelName,
            Long schoolClassId, String schoolClassName,
            BigDecimal amount, String currency, String label) {}
    public record ClassFeeUpsertRequest(
            @NotNull Long academicYearId,
            @NotNull Long schoolClassId,
            Long feeCategoryId,
            @NotNull @DecimalMin("0.00") @Digits(integer = 10, fraction = 2) BigDecimal amount,
            String label,
            Boolean applyToPupils) {}

    public record PaymentRequest(
            @NotNull Long studentId, @NotNull Long academicYearId, @NotNull Long feeCategoryId,
            @NotNull @DecimalMin("0.01") BigDecimal amount, String method, String note,
            String requestKey, Boolean confirmOverpayment) {
        public PaymentRequest(Long studentId, Long academicYearId, Long feeCategoryId,
                              BigDecimal amount, String method, String note) {
            this(studentId, academicYearId, feeCategoryId, amount, method, note, null, false);
        }
    }
    public record CancelRequest(
            @NotBlank @jakarta.validation.constraints.Size(max = 255) String reason) {}
    public record PaymentResponse(
            Long id, Long studentId, String studentName, String studentNumber,
            Long academicYearId, Long feeCategoryId, String feeCategoryName,
            BigDecimal amount, String currency, Instant paidAt, String method, String note,
            Instant cancelledAt, String cancelledBy, String cancelReason) {}

    public record ChargeLine(
            Long chargeId, Long feeCategoryId, String feeCategoryCode, String feeCategoryName,
            String label, BigDecimal amountDue, BigDecimal amountPaid, BigDecimal balance, String currency) {}

    public record StudentAccountResponse(
            Long studentId, String studentNumber, String studentName,
            Long schoolClassId, String schoolClassName,
            Long academicYearId, String academicYearCode,
            BigDecimal totalDue, BigDecimal totalPaid, BigDecimal totalBalance,
            List<ChargeLine> lines, List<PaymentResponse> payments) {}

    public record TimelineResult(
            Long id, String periodLabel, String subjectCode, String subjectName,
            BigDecimal score, BigDecimal maxScore, BigDecimal coefficient,
            String teacherName, String teacherNumber) {}

    public record TimelineYearBlock(
            Long academicYearId, String academicYearCode,
            Long schoolClassId, String schoolClassName,
            EnrollmentStatus status,
            List<ClassSubjectResponse> subjects,
            List<TeachingAssignmentResponse> teachers,
            List<TimelineResult> results) {}

    public record StudentTimelineResponse(
            Long studentId, String studentNumber, String firstName, String lastName,
            List<TimelineYearBlock> history) {}

    public record DashboardStats(
            long students, long teachers, long parents, long classes, long subjects,
            BigDecimal feesDue, BigDecimal feesPaid, BigDecimal feesBalance,
            List<NamedCount> studentsPerClass,
            List<NamedAmount> paymentsByCategory,
            String academicYearCode,
            long seatsCapacity,
            long seatsUsed,
            BigDecimal collectionPercent,
            long unpaidPupils,
            List<RecentPayment> recentPayments,
            List<NamedAmount> topClassesByBalance) {}

    public record NamedCount(String name, long count) {}
    public record NamedAmount(String name, BigDecimal amount) {}
    public record RecentPayment(
            Long id, String studentName, String studentNumber, String feeCategoryName,
            BigDecimal amount, String currency, Instant paidAt, String method) {}

    public record LastActionResponse(String summary, Instant at) {}
    public record ProfileResponse(
            String username,
            String email,
            String displayName,
            String theme,
            String avatarUrl,
            List<String> roles,
            List<String> permissions,
            LastActionResponse lastAction) {}
    public record ProfileUpdateRequest(String displayName, String theme) {}

    public record NotificationItem(
            String id, String severity, String title, String detail, String href,
            java.time.Instant createdAt, boolean read) {
        public NotificationItem(String id, String severity, String title, String detail,
                                String href, java.time.Instant createdAt) {
            this(id, severity, title, detail, href, createdAt, false);
        }
    }

    public record NotificationsResponse(int count, List<NotificationItem> items) {}

    public record ImportResult(int imported, int skipped, int payments, String message) {}
    public record YearDetailResponse(AcademicYearResponse year, List<SchoolClassResponse> classes) {}
}
