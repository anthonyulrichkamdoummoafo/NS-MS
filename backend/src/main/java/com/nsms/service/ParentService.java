package com.nsms.service;

import com.nsms.domain.AcademicYear;
import com.nsms.domain.Enrollment;
import com.nsms.domain.EnrollmentStatus;
import com.nsms.domain.ParentGuardian;
import com.nsms.domain.StudentGuardian;
import com.nsms.error.ApiException;
import com.nsms.repository.AcademicYearRepository;
import com.nsms.repository.EnrollmentRepository;
import com.nsms.repository.ParentGuardianRepository;
import com.nsms.repository.StudentGuardianRepository;
import com.nsms.web.dto.Dtos.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ParentService {

    private final ParentGuardianRepository parentRepository;
    private final StudentGuardianRepository studentGuardianRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final AcademicYearRepository academicYearRepository;
    private final PersonNumberGenerator personNumberGenerator;

    public ParentService(
            ParentGuardianRepository parentRepository,
            StudentGuardianRepository studentGuardianRepository,
            EnrollmentRepository enrollmentRepository,
            AcademicYearRepository academicYearRepository,
            PersonNumberGenerator personNumberGenerator
    ) {
        this.parentRepository = parentRepository;
        this.studentGuardianRepository = studentGuardianRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.academicYearRepository = academicYearRepository;
        this.personNumberGenerator = personNumberGenerator;
    }

    @Transactional(readOnly = true)
    public List<ParentResponse> list(String q, Long academicYearId, Long classId) {
        Set<Long> parentIdsInScope = null;
        if (academicYearId != null || classId != null) {
            List<Enrollment> enrollments = academicYearId != null
                    ? enrollmentRepository.findByAcademicYearId(academicYearId)
                    : enrollmentRepository.findAll();
            parentIdsInScope = enrollments.stream()
                    .filter(e -> classId == null || e.getSchoolClass().getId().equals(classId))
                    .flatMap(e -> studentGuardianRepository.findByStudentId(e.getStudent().getId()).stream())
                    .map(sg -> sg.getParent().getId())
                    .collect(Collectors.toSet());
        }

        Set<Long> scope = parentIdsInScope;
        return parentRepository.findAllByOrderByLastNameAscFirstNameAsc().stream()
                .filter(p -> scope == null || scope.contains(p.getId()))
                .filter(p -> q == null || q.isBlank()
                        || contains(p.getParentNumber(), q)
                        || contains(p.getFirstName(), q)
                        || contains(p.getLastName(), q)
                        || contains(p.getEmail(), q)
                        || contains(p.getPhone(), q))
                .map(this::toParentResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ParentDetailResponse get(Long id) {
        ParentGuardian parent = parentRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Parent not found"));
        return toDetail(parent);
    }

    @Transactional(readOnly = true)
    public ParentDetailResponse getByNumber(String parentNumber) {
        ParentGuardian parent = parentRepository.findByParentNumber(parentNumber)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Parent not found"));
        return toDetail(parent);
    }

    @Transactional
    public ParentDetailResponse create(ParentCreateRequest request) {
        AcademicYear year = academicYearRepository.findById(request.academicYearId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Academic year not found"));
        ParentGuardian parent = new ParentGuardian();
        parent.setParentNumber(personNumberGenerator.allocate(year.getStartYear()));
        parent.setFirstName(request.firstName().trim());
        parent.setLastName(request.lastName().trim());
        parent.setEmail(blankToNull(request.email()));
        parent.setPhone(blankToNull(request.phone()));
        parent.setRelationship(blankToNull(request.relationship()));
        return toDetail(parentRepository.save(parent));
    }

    @Transactional
    public ParentDetailResponse update(Long id, ParentUpdateRequest request) {
        ParentGuardian parent = parentRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Parent not found"));
        parent.setFirstName(request.firstName().trim());
        parent.setLastName(request.lastName().trim());
        parent.setEmail(blankToNull(request.email()));
        parent.setPhone(blankToNull(request.phone()));
        parent.setRelationship(blankToNull(request.relationship()));
        return toDetail(parentRepository.save(parent));
    }

    private ParentDetailResponse toDetail(ParentGuardian parent) {
        List<ParentChildInfo> children = studentGuardianRepository.findByParentId(parent.getId()).stream()
                .map(this::toChildInfo)
                .toList();
        return new ParentDetailResponse(toParentResponse(parent), children);
    }

    private ParentChildInfo toChildInfo(StudentGuardian link) {
        var student = link.getStudent();
        Enrollment current = enrollmentRepository.findByStudentId(student.getId()).stream()
                .sorted(Comparator.comparing((Enrollment e) -> e.getAcademicYear().getStartYear()).reversed())
                .filter(e -> e.getStatus() == EnrollmentStatus.ACTIVE)
                .findFirst()
                .orElseGet(() -> enrollmentRepository.findByStudentId(student.getId()).stream()
                        .sorted(Comparator.comparing((Enrollment e) -> e.getAcademicYear().getStartYear()).reversed())
                        .findFirst()
                        .orElse(null));
        return new ParentChildInfo(
                student.getId(),
                student.getStudentNumber(),
                student.getFirstName(),
                student.getLastName(),
                student.getDateOfBirth(),
                student.getGender(),
                current != null ? current.getSchoolClass().getName() : null,
                current != null ? current.getAcademicYear().getCode() : null,
                link.getRelationship(),
                link.isPrimaryContact()
        );
    }

    private ParentResponse toParentResponse(ParentGuardian parent) {
        int childCount = studentGuardianRepository.findByParentId(parent.getId()).size();
        return new ParentResponse(
                parent.getId(),
                parent.getParentNumber(),
                parent.getFirstName(),
                parent.getLastName(),
                parent.getEmail(),
                parent.getPhone(),
                parent.getRelationship(),
                parent.getCreatedAt(),
                childCount
        );
    }

    private static boolean contains(String value, String q) {
        return value != null && value.toLowerCase().contains(q.toLowerCase());
    }

    private static String blankToNull(String value) {
        if (value == null || value.isBlank()) return null;
        return value.trim();
    }
}
