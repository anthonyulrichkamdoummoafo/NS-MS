package com.nsms.service;

import com.nsms.domain.*;
import com.nsms.error.ApiException;
import com.nsms.repository.*;
import com.nsms.web.dto.Dtos.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class StudentService {

    private final StudentRepository studentRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final AcademicYearRepository academicYearRepository;
    private final SchoolClassService schoolClassService;
    private final PersonNumberGenerator personNumberGenerator;
    private final ParentGuardianRepository parentRepository;
    private final StudentGuardianRepository studentGuardianRepository;
    private final FeeService feeService;
    private final PaymentRepository paymentRepository;
    private final StudentChargeRepository studentChargeRepository;

    public StudentService(
            StudentRepository studentRepository,
            EnrollmentRepository enrollmentRepository,
            AcademicYearRepository academicYearRepository,
            SchoolClassService schoolClassService,
            PersonNumberGenerator personNumberGenerator,
            ParentGuardianRepository parentRepository,
            StudentGuardianRepository studentGuardianRepository,
            FeeService feeService,
            PaymentRepository paymentRepository,
            StudentChargeRepository studentChargeRepository
    ) {
        this.studentRepository = studentRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.academicYearRepository = academicYearRepository;
        this.schoolClassService = schoolClassService;
        this.personNumberGenerator = personNumberGenerator;
        this.parentRepository = parentRepository;
        this.studentGuardianRepository = studentGuardianRepository;
        this.feeService = feeService;
        this.paymentRepository = paymentRepository;
        this.studentChargeRepository = studentChargeRepository;
    }

    @Transactional(readOnly = true)
    public List<StudentResponse> list(Long academicYearId, Long classId, String q) {
        return studentRepository.search(academicYearId, classId, q).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public StudentResponse get(Long id) {
        return toResponse(require(id));
    }

    @Transactional
    public StudentResponse create(StudentCreateRequest request) {
        AcademicYear year = academicYearRepository.findById(request.academicYearId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Academic year not found"));
        SchoolClass schoolClass = schoolClassService.require(request.schoolClassId());
        if (!schoolClass.getAcademicYear().getId().equals(year.getId())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Class does not belong to the selected academic year");
        }

        Student student = new Student();
        student.setStudentNumber(personNumberGenerator.allocatePupil(
                    schoolClass.getGradeLevel().getCode(), year.getStartYear()));
        student.setFirstName(request.firstName().trim());
        student.setLastName(request.lastName().trim());
        student.setDateOfBirth(request.dateOfBirth());
        student.setGender(request.gender());
        student = studentRepository.save(student);

        Enrollment enrollment = new Enrollment();
        enrollment.setStudent(student);
        enrollment.setSchoolClass(schoolClass);
        enrollment.setAcademicYear(year);
        enrollment.setStatus(EnrollmentStatus.ACTIVE);
        enrollmentRepository.save(enrollment);

        linkParents(student, year.getStartYear(), request.parents());
        feeService.ensureTuitionCharge(student, year, schoolClass);

        return toResponse(student);
    }

    @Transactional
    public StudentResponse update(Long id, StudentUpdateRequest request) {
        Student student = require(id);
        student.setFirstName(request.firstName().trim());
        student.setLastName(request.lastName().trim());
        student.setDateOfBirth(request.dateOfBirth());
        student.setGender(request.gender());
        studentRepository.save(student);

        if (request.schoolClassId() != null) {
            Enrollment active = enrollmentRepository.findByStudentId(id).stream()
                    .filter(e -> e.getStatus() == EnrollmentStatus.ACTIVE)
                    .findFirst()
                    .orElse(null);
            if (active != null) {
                SchoolClass schoolClass = schoolClassService.require(request.schoolClassId());
                if (!schoolClass.getAcademicYear().getId().equals(active.getAcademicYear().getId())) {
                    throw new ApiException(HttpStatus.BAD_REQUEST, "Class must belong to the enrollment year");
                }
                active.setSchoolClass(schoolClass);
                enrollmentRepository.save(active);
            }
        }

        if (request.parents() == null) return toResponse(student); // not sent: keep existing links
        studentGuardianRepository.deleteByStudentId(id);
        studentGuardianRepository.flush(); // delete old links before inserting the new ones
        int startYear = enrollmentRepository.findByStudentId(id).stream()
                .map(e -> e.getAcademicYear().getStartYear())
                .findFirst()
                .orElse(java.time.Year.now().getValue());
        linkParents(student, startYear, request.parents());
        return toResponse(student);
    }

    @Transactional
    public void delete(Long id) {
        Student student = require(id);
        if (!paymentRepository.findByStudentIdOrderByPaidAtDesc(id).isEmpty()) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "This pupil has recorded payments and cannot be deleted");
        }
        studentChargeRepository.deleteAll(studentChargeRepository.findByStudentId(id));
        studentGuardianRepository.deleteByStudentId(id);
        enrollmentRepository.findByStudentId(id).forEach(enrollmentRepository::delete);
        studentRepository.delete(student);
    }

    Student require(Long id) {
        return studentRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Student not found"));
    }

    private void linkParents(Student student, int startYear, List<ParentInput> parents) {
        if (parents == null) return;
        List<ParentInput> valid = parents.stream()
                .filter(p -> p != null && p.firstName() != null && !p.firstName().isBlank()
                        && p.lastName() != null && !p.lastName().isBlank())
                .toList();
        if (valid.size() > 2) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "A pupil can have at most 2 parents");
        }
        for (ParentInput input : valid) {
            ParentGuardian parent = null;
            if (input.id() != null) {
                ParentGuardian existing = parentRepository.findById(input.id())
                        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Parent not found"));
                boolean sameName = existing.getFirstName().equalsIgnoreCase(input.firstName().trim())
                        && existing.getLastName().equalsIgnoreCase(input.lastName().trim());
                // This pupil's old links are already removed, so any link left belongs to a sibling.
                // A new name on a shared parent means a different person: never rename it for siblings.
                if (sameName || studentGuardianRepository.findByParentId(existing.getId()).isEmpty()) {
                    existing.setFirstName(input.firstName().trim());
                    existing.setLastName(input.lastName().trim());
                    // null = not sent (keep), blank = cleared by the user
                    if (input.email() != null) existing.setEmail(blankToNull(input.email()));
                    if (input.phone() != null) existing.setPhone(blankToNull(input.phone()));
                    parent = parentRepository.save(existing);
                }
            }
            if (parent == null) {
                parent = new ParentGuardian();
                parent.setParentNumber(personNumberGenerator.allocate(startYear));
                parent.setFirstName(input.firstName().trim());
                parent.setLastName(input.lastName().trim());
                parent.setEmail(blankToNull(input.email()));
                parent.setPhone(blankToNull(input.phone()));
                parent.setRelationship(input.relationship());
                parent = parentRepository.save(parent);
            }
            StudentGuardian link = new StudentGuardian();
            link.setStudent(student);
            link.setParent(parent);
            link.setRelationship(input.relationship());
            link.setPrimaryContact(Boolean.TRUE.equals(input.primaryContact()));
            link.setFinanciallyResponsible(input.financiallyResponsible() == null || input.financiallyResponsible());
            studentGuardianRepository.save(link);
        }
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private StudentResponse toResponse(Student student) {
        List<EnrollmentResponse> enrollments = enrollmentRepository.findByStudentId(student.getId()).stream()
                .map(e -> new EnrollmentResponse(
                        e.getId(), e.getSchoolClass().getId(), e.getSchoolClass().getName(),
                        e.getAcademicYear().getId(), e.getAcademicYear().getCode(),
                        e.getStatus(), e.getEnrolledAt()))
                .toList();
        List<ParentLinkResponse> parents = studentGuardianRepository.findByStudentId(student.getId()).stream()
                .map(sg -> new ParentLinkResponse(
                        sg.getParent().getId(), sg.getParent().getParentNumber(),
                        sg.getParent().getFirstName(), sg.getParent().getLastName(),
                        sg.getParent().getEmail(), sg.getParent().getPhone(),
                        sg.getRelationship(), sg.isPrimaryContact(), sg.isFinanciallyResponsible()))
                .toList();
        return new StudentResponse(
                student.getId(), student.getStudentNumber(), student.getFirstName(), student.getLastName(),
                student.getDateOfBirth(), student.getGender(), student.getCreatedAt(),
                enrollments, parents);
    }
}
