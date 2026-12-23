package com.nsms.service;

import com.nsms.domain.AcademicYear;
import com.nsms.domain.SchoolClass;
import com.nsms.domain.Teacher;
import com.nsms.domain.TeachingAssignment;
import com.nsms.error.ApiException;
import com.nsms.repository.*;
import com.nsms.web.dto.Dtos.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class TeacherService {

    private final TeacherRepository teacherRepository;
    private final TeachingAssignmentRepository assignmentRepository;
    private final AcademicYearRepository academicYearRepository;
    private final SchoolClassRepository schoolClassRepository;
    private final SubjectRepository subjectRepository;
    private final PersonNumberGenerator personNumberGenerator;
    private final EnrollmentRepository enrollmentRepository;

    public TeacherService(
            TeacherRepository teacherRepository,
            TeachingAssignmentRepository assignmentRepository,
            AcademicYearRepository academicYearRepository,
            SchoolClassRepository schoolClassRepository,
            SubjectRepository subjectRepository,
            PersonNumberGenerator personNumberGenerator,
            EnrollmentRepository enrollmentRepository
    ) {
        this.teacherRepository = teacherRepository;
        this.assignmentRepository = assignmentRepository;
        this.academicYearRepository = academicYearRepository;
        this.schoolClassRepository = schoolClassRepository;
        this.subjectRepository = subjectRepository;
        this.personNumberGenerator = personNumberGenerator;
        this.enrollmentRepository = enrollmentRepository;
    }

    @Transactional(readOnly = true)
    public List<TeacherResponse> list(Long academicYearId, Long classId, String q, Boolean active) {
        // Class filter narrows the list; year alone only shapes displayed class names.
        final Set<Long> classTeacherScope;
        if (classId != null) {
            Set<Long> teacherIds = assignmentRepository.findBySchoolClassIdAndActiveTrue(classId).stream()
                    .filter(a -> academicYearId == null || a.getAcademicYear().getId().equals(academicYearId))
                    .map(a -> a.getTeacher().getId())
                    .collect(Collectors.toSet());
            schoolClassRepository.findById(classId).ifPresent(c -> {
                if (c.getClassTeacher() != null) teacherIds.add(c.getClassTeacher().getId());
            });
            classTeacherScope = teacherIds;
        } else {
            classTeacherScope = null;
        }
        return teacherRepository.findAllByOrderByLastNameAscFirstNameAsc().stream()
                .filter(t -> classTeacherScope == null || classTeacherScope.contains(t.getId()))
                .filter(t -> active == null || t.isActive() == active)
                .filter(t -> q == null || q.isBlank()
                        || contains(t.getTeacherNumber(), q)
                        || contains(t.getFirstName(), q)
                        || contains(t.getLastName(), q)
                        || contains(t.getEmail(), q)
                        || contains(t.getPhone(), q))
                .map(t -> toResponse(t, academicYearId))
                .toList();
    }

    @Transactional(readOnly = true)
    public TeacherDetailResponse get(Long id, Long academicYearId) {
        Teacher teacher = teacherRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Teacher not found"));
        List<TeachingAssignmentResponse> assignments = (academicYearId == null
                ? assignmentRepository.findByTeacherId(id)
                : assignmentRepository.findByTeacherIdAndAcademicYearIdAndActiveTrue(id, academicYearId))
                .stream()
                .filter(TeachingAssignment::isActive)
                .map(this::toAssignment)
                .toList();
        List<SchoolClassResponse> homeroom = schoolClassRepository.findAll().stream()
                .filter(c -> c.getClassTeacher() != null && c.getClassTeacher().getId().equals(id))
                .filter(c -> academicYearId == null || c.getAcademicYear().getId().equals(academicYearId))
                .map(this::toClassResponse)
                .toList();
        return new TeacherDetailResponse(toResponse(teacher, academicYearId), assignments, homeroom);
    }

    @Transactional
    public TeacherResponse create(TeacherRequest request) {
        AcademicYear year = academicYearRepository.findById(request.academicYearId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Academic year not found"));
        Teacher teacher = new Teacher();
        teacher.setTeacherNumber(personNumberGenerator.allocate(year.getStartYear()));
        teacher.setFirstName(request.firstName().trim());
        teacher.setLastName(request.lastName().trim());
        teacher.setEmail(request.email());
        teacher.setPhone(request.phone());
        teacher.setActive(request.active() == null || request.active());
        return toResponse(teacherRepository.save(teacher), request.academicYearId());
    }

    @Transactional
    public TeacherResponse update(Long id, TeacherRequest request) {
        Teacher teacher = teacherRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Teacher not found"));
        teacher.setFirstName(request.firstName().trim());
        teacher.setLastName(request.lastName().trim());
        teacher.setEmail(request.email());
        teacher.setPhone(request.phone());
        if (request.active() != null) teacher.setActive(request.active());
        return toResponse(teacherRepository.save(teacher), request.academicYearId());
    }

    @Transactional
    public TeachingAssignmentResponse assign(TeachingAssignmentRequest request) {
        Teacher teacher = teacherRepository.findById(request.teacherId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Teacher not found"));
        var schoolClass = schoolClassRepository.findById(request.schoolClassId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Class not found"));
        var subject = subjectRepository.findById(request.subjectId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Subject not found"));
        var year = academicYearRepository.findById(request.academicYearId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Academic year not found"));
        TeachingAssignment assignment = new TeachingAssignment();
        assignment.setTeacher(teacher);
        assignment.setSchoolClass(schoolClass);
        assignment.setSubject(subject);
        assignment.setAcademicYear(year);
        return toAssignment(assignmentRepository.save(assignment));
    }

    @Transactional(readOnly = true)
    public List<TeachingAssignmentResponse> assignmentsForClass(Long classId, Long yearId) {
        return assignmentRepository.findBySchoolClassIdAndAcademicYearIdAndActiveTrue(classId, yearId)
                .stream().map(this::toAssignment).toList();
    }

    private TeacherResponse toResponse(Teacher t, Long academicYearId) {
        List<String> classNames = assignmentRepository.findByTeacherId(t.getId()).stream()
                .filter(TeachingAssignment::isActive)
                .filter(a -> academicYearId == null || a.getAcademicYear().getId().equals(academicYearId))
                .map(a -> a.getSchoolClass().getName())
                .distinct()
                .sorted()
                .toList();
        List<String> homeroomNames = schoolClassRepository.findAll().stream()
                .filter(c -> c.getClassTeacher() != null && Objects.equals(c.getClassTeacher().getId(), t.getId()))
                .filter(c -> academicYearId == null || c.getAcademicYear().getId().equals(academicYearId))
                .map(SchoolClass::getName)
                .toList();
        List<String> all = java.util.stream.Stream.concat(classNames.stream(), homeroomNames.stream())
                .distinct()
                .sorted()
                .toList();
        return new TeacherResponse(t.getId(), t.getTeacherNumber(), t.getFirstName(), t.getLastName(),
                t.getEmail(), t.getPhone(), t.isActive(), all);
    }

    private SchoolClassResponse toClassResponse(SchoolClass schoolClass) {
        long count = enrollmentRepository.countBySchoolClassId(schoolClass.getId());
        Teacher teacher = schoolClass.getClassTeacher();
        return new SchoolClassResponse(
                schoolClass.getId(),
                schoolClass.getName(),
                schoolClass.getAcademicYear().getId(),
                schoolClass.getAcademicYear().getCode(),
                schoolClass.getGradeLevel().getId(),
                schoolClass.getGradeLevel().getName(),
                schoolClass.getCapacity(),
                count,
                teacher != null ? teacher.getId() : null,
                teacher != null ? teacher.getLastName() + " " + teacher.getFirstName() : null,
                teacher != null ? teacher.getTeacherNumber() : null
        );
    }

    private TeachingAssignmentResponse toAssignment(TeachingAssignment a) {
        return new TeachingAssignmentResponse(
                a.getId(), a.getTeacher().getId(),
                a.getTeacher().getLastName() + " " + a.getTeacher().getFirstName(),
                a.getTeacher().getTeacherNumber(),
                a.getSchoolClass().getId(), a.getSchoolClass().getName(),
                a.getSubject().getId(), a.getSubject().getName(),
                a.getAcademicYear().getId(), a.getAcademicYear().getCode(),
                a.isActive());
    }

    private static boolean contains(String value, String q) {
        return value != null && value.toLowerCase().contains(q.toLowerCase());
    }
}
