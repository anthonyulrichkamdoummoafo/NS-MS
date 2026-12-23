package com.nsms.service;

import com.nsms.domain.AcademicYear;
import com.nsms.domain.ClassSubjectAssignment;
import com.nsms.domain.Enrollment;
import com.nsms.domain.GradeLevel;
import com.nsms.domain.SchoolClass;
import com.nsms.domain.Teacher;
import com.nsms.error.ApiException;
import com.nsms.repository.AcademicYearRepository;
import com.nsms.repository.ClassSubjectAssignmentRepository;
import com.nsms.repository.EnrollmentRepository;
import com.nsms.repository.GradeLevelRepository;
import com.nsms.repository.SchoolClassRepository;
import com.nsms.repository.TeacherRepository;
import com.nsms.web.dto.Dtos.ClassDetailResponse;
import com.nsms.web.dto.Dtos.ClassStudentSummary;
import com.nsms.web.dto.Dtos.ClassSubjectResponse;
import com.nsms.web.dto.Dtos.SchoolClassRequest;
import com.nsms.web.dto.Dtos.SchoolClassResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class SchoolClassService {

    private final SchoolClassRepository classRepository;
    private final AcademicYearRepository yearRepository;
    private final GradeLevelRepository gradeLevelRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final TeacherRepository teacherRepository;
    private final ClassSubjectAssignmentRepository assignmentRepository;

    public SchoolClassService(
            SchoolClassRepository classRepository,
            AcademicYearRepository yearRepository,
            GradeLevelRepository gradeLevelRepository,
            EnrollmentRepository enrollmentRepository,
            TeacherRepository teacherRepository,
            ClassSubjectAssignmentRepository assignmentRepository
    ) {
        this.classRepository = classRepository;
        this.yearRepository = yearRepository;
        this.gradeLevelRepository = gradeLevelRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.teacherRepository = teacherRepository;
        this.assignmentRepository = assignmentRepository;
    }

    @Transactional(readOnly = true)
    public List<SchoolClassResponse> list(Long academicYearId) {
        List<SchoolClass> classes = academicYearId == null
                ? classRepository.findAll()
                : classRepository.findByAcademicYearIdOrderByNameAsc(academicYearId);
        return classes.stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public ClassDetailResponse get(Long id) {
        SchoolClass schoolClass = require(id);
        List<ClassStudentSummary> students = enrollmentRepository
                .findBySchoolClassIdOrderByStudent_LastNameAscStudent_FirstNameAsc(id)
                .stream()
                .map(Enrollment::getStudent)
                .map(s -> new ClassStudentSummary(
                        s.getId(), s.getStudentNumber(), s.getFirstName(), s.getLastName(), s.getGender()))
                .toList();
        List<ClassSubjectResponse> subjects = assignmentRepository
                .findBySchoolClassIdOrderBySubject_NameAsc(id)
                .stream()
                .filter(ClassSubjectAssignment::isActive)
                .map(a -> new ClassSubjectResponse(
                        a.getId(),
                        a.getSchoolClass().getId(),
                        a.getSubject().getId(),
                        a.getSubject().getCode(),
                        a.getSubject().getName(),
                        a.getCoefficient(),
                        a.isActive()))
                .toList();
        return new ClassDetailResponse(toResponse(schoolClass), students, subjects);
    }

    @Transactional
    public SchoolClassResponse create(SchoolClassRequest request) {
        AcademicYear year = yearRepository.findById(request.academicYearId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Academic year not found"));
        GradeLevel grade = gradeLevelRepository.findById(request.gradeLevelId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Grade level not found"));
        SchoolClass schoolClass = new SchoolClass();
        schoolClass.setName(request.name().trim());
        schoolClass.setAcademicYear(year);
        schoolClass.setGradeLevel(grade);
        schoolClass.setCapacity(request.capacity());
        schoolClass.setClassTeacher(resolveTeacher(request.classTeacherId()));
        return toResponse(classRepository.save(schoolClass));
    }

    @Transactional
    public SchoolClassResponse update(Long id, SchoolClassRequest request) {
        SchoolClass schoolClass = require(id);
        GradeLevel grade = gradeLevelRepository.findById(request.gradeLevelId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Grade level not found"));
        schoolClass.setName(request.name().trim());
        schoolClass.setGradeLevel(grade);
        schoolClass.setCapacity(request.capacity());
        schoolClass.setClassTeacher(resolveTeacher(request.classTeacherId()));
        return toResponse(classRepository.save(schoolClass));
    }

    SchoolClass require(Long id) {
        return classRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Class not found"));
    }

    private Teacher resolveTeacher(Long teacherId) {
        if (teacherId == null) return null;
        return teacherRepository.findById(teacherId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Teacher not found"));
    }

    private SchoolClassResponse toResponse(SchoolClass schoolClass) {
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
}
