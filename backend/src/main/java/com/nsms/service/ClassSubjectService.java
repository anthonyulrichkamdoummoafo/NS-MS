package com.nsms.service;

import com.nsms.domain.ClassSubjectAssignment;
import com.nsms.domain.SchoolClass;
import com.nsms.domain.Subject;
import com.nsms.error.ApiException;
import com.nsms.repository.ClassSubjectAssignmentRepository;
import com.nsms.web.dto.Dtos.ClassSubjectCoefficientRequest;
import com.nsms.web.dto.Dtos.ClassSubjectRequest;
import com.nsms.web.dto.Dtos.ClassSubjectResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ClassSubjectService {

    private final ClassSubjectAssignmentRepository assignmentRepository;
    private final SchoolClassService schoolClassService;
    private final SubjectService subjectService;

    public ClassSubjectService(
            ClassSubjectAssignmentRepository assignmentRepository,
            SchoolClassService schoolClassService,
            SubjectService subjectService
    ) {
        this.assignmentRepository = assignmentRepository;
        this.schoolClassService = schoolClassService;
        this.subjectService = subjectService;
    }

    @Transactional(readOnly = true)
    public List<ClassSubjectResponse> listForClass(Long classId) {
        schoolClassService.require(classId);
        return assignmentRepository.findBySchoolClassIdOrderBySubject_NameAsc(classId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public ClassSubjectResponse assign(Long classId, ClassSubjectRequest request) {
        SchoolClass schoolClass = schoolClassService.require(classId);
        Subject subject = subjectService.require(request.subjectId());
        if (assignmentRepository.existsBySchoolClassIdAndSubjectId(classId, subject.getId())) {
            throw new ApiException(HttpStatus.CONFLICT, "Subject already assigned to this class");
        }
        ClassSubjectAssignment assignment = new ClassSubjectAssignment();
        assignment.setSchoolClass(schoolClass);
        assignment.setSubject(subject);
        assignment.setCoefficient(request.coefficient());
        assignment.setActive(true);
        return toResponse(assignmentRepository.save(assignment));
    }

    @Transactional
    public ClassSubjectResponse updateCoefficient(Long classId, Long subjectId, ClassSubjectCoefficientRequest request) {
        ClassSubjectAssignment assignment = assignmentRepository
                .findBySchoolClassIdAndSubjectId(classId, subjectId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Class subject assignment not found"));
        assignment.setCoefficient(request.coefficient());
        assignment.setActive(true);
        return toResponse(assignmentRepository.save(assignment));
    }

    @Transactional
    public void remove(Long classId, Long subjectId) {
        ClassSubjectAssignment assignment = assignmentRepository
                .findBySchoolClassIdAndSubjectId(classId, subjectId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Class subject assignment not found"));
        assignment.setActive(false);
        assignmentRepository.save(assignment);
    }

    private ClassSubjectResponse toResponse(ClassSubjectAssignment assignment) {
        return new ClassSubjectResponse(
                assignment.getId(),
                assignment.getSchoolClass().getId(),
                assignment.getSubject().getId(),
                assignment.getSubject().getCode(),
                assignment.getSubject().getName(),
                assignment.getCoefficient(),
                assignment.isActive()
        );
    }
}
