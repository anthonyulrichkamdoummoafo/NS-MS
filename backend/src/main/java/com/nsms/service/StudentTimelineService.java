package com.nsms.service;

import com.nsms.domain.Enrollment;
import com.nsms.domain.Student;
import com.nsms.repository.AssessmentResultRepository;
import com.nsms.repository.ClassSubjectAssignmentRepository;
import com.nsms.repository.EnrollmentRepository;
import com.nsms.web.dto.Dtos.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

@Service
public class StudentTimelineService {

    private final StudentService studentService;
    private final EnrollmentRepository enrollmentRepository;
    private final ClassSubjectAssignmentRepository classSubjectAssignmentRepository;
    private final AssessmentResultRepository assessmentResultRepository;
    private final TeacherService teacherService;

    public StudentTimelineService(
            StudentService studentService,
            EnrollmentRepository enrollmentRepository,
            ClassSubjectAssignmentRepository classSubjectAssignmentRepository,
            AssessmentResultRepository assessmentResultRepository,
            TeacherService teacherService
    ) {
        this.studentService = studentService;
        this.enrollmentRepository = enrollmentRepository;
        this.classSubjectAssignmentRepository = classSubjectAssignmentRepository;
        this.assessmentResultRepository = assessmentResultRepository;
        this.teacherService = teacherService;
    }

    @Transactional(readOnly = true)
    public StudentTimelineResponse timeline(Long studentId) {
        Student student = studentService.require(studentId);
        List<Enrollment> enrollments = enrollmentRepository.findByStudentId(studentId).stream()
                .sorted(Comparator.comparing(e -> e.getAcademicYear().getStartYear()))
                .toList();

        List<TimelineYearBlock> blocks = enrollments.stream().map(enrollment -> {
            Long classId = enrollment.getSchoolClass().getId();
            Long yearId = enrollment.getAcademicYear().getId();
            List<ClassSubjectResponse> subjects = classSubjectAssignmentRepository
                    .findBySchoolClassIdOrderBySubject_NameAsc(classId).stream()
                    .filter(a -> a.isActive())
                    .map(a -> new ClassSubjectResponse(
                            a.getId(), classId, a.getSubject().getId(), a.getSubject().getCode(),
                            a.getSubject().getName(), a.getCoefficient(), a.isActive()))
                    .toList();
            List<TeachingAssignmentResponse> teachers = teacherService.assignmentsForClass(classId, yearId);
            List<TimelineResult> results = assessmentResultRepository.findByStudentIdOrderByRecordedAtAsc(studentId)
                    .stream()
                    .filter(r -> r.getAcademicYear().getId().equals(yearId))
                    .map(r -> {
                        var coeff = subjects.stream()
                                .filter(s -> s.subjectId().equals(r.getSubject().getId()))
                                .map(ClassSubjectResponse::coefficient)
                                .findFirst().orElse(null);
                        return new TimelineResult(
                                r.getId(), r.getPeriodLabel(), r.getSubject().getCode(), r.getSubject().getName(),
                                r.getScore(), r.getMaxScore(), coeff,
                                r.getTeacher() != null ? r.getTeacher().getLastName() + " " + r.getTeacher().getFirstName() : null,
                                r.getTeacher() != null ? r.getTeacher().getTeacherNumber() : null);
                    }).toList();
            return new TimelineYearBlock(
                    yearId, enrollment.getAcademicYear().getCode(),
                    classId, enrollment.getSchoolClass().getName(),
                    enrollment.getStatus(), subjects, teachers, results);
        }).toList();

        return new StudentTimelineResponse(
                student.getId(), student.getStudentNumber(),
                student.getFirstName(), student.getLastName(), blocks);
    }
}
