package com.nsms.service;

import com.nsms.domain.ClassSubjectAssignment;
import com.nsms.domain.Subject;
import com.nsms.error.ApiException;
import com.nsms.repository.ClassSubjectAssignmentRepository;
import com.nsms.repository.SubjectRepository;
import com.nsms.web.dto.Dtos.SubjectClassAssignment;
import com.nsms.web.dto.Dtos.SubjectRequest;
import com.nsms.web.dto.Dtos.SubjectResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class SubjectService {

    private final SubjectRepository repository;
    private final ClassSubjectAssignmentRepository assignmentRepository;

    public SubjectService(SubjectRepository repository, ClassSubjectAssignmentRepository assignmentRepository) {
        this.repository = repository;
        this.assignmentRepository = assignmentRepository;
    }

    @Transactional(readOnly = true)
    public List<SubjectResponse> list(Boolean activeOnly, Long academicYearId) {
        List<Subject> subjects = Boolean.TRUE.equals(activeOnly)
                ? repository.findByActiveTrueOrderByNameAsc()
                : repository.findAllByOrderByNameAsc();
        return subjects.stream().map(s -> toResponse(s, academicYearId)).toList();
    }

    @Transactional(readOnly = true)
    public SubjectResponse get(Long id, Long academicYearId) {
        return toResponse(require(id), academicYearId);
    }

    @Transactional
    public SubjectResponse create(SubjectRequest request) {
        if (repository.existsByCode(request.code())) {
            throw new ApiException(HttpStatus.CONFLICT, "Subject code already exists");
        }
        Subject subject = new Subject();
        subject.setCode(request.code().trim().toUpperCase());
        subject.setName(request.name().trim());
        subject.setDescription(request.description());
        subject.setActive(request.active() == null || request.active());
        return toResponse(repository.save(subject), null);
    }

    @Transactional
    public SubjectResponse update(Long id, SubjectRequest request) {
        Subject subject = require(id);
        repository.findByCode(request.code().trim().toUpperCase())
                .filter(existing -> !existing.getId().equals(id))
                .ifPresent(existing -> {
                    throw new ApiException(HttpStatus.CONFLICT, "Subject code already exists");
                });
        subject.setCode(request.code().trim().toUpperCase());
        subject.setName(request.name().trim());
        subject.setDescription(request.description());
        if (request.active() != null) {
            subject.setActive(request.active());
        }
        return toResponse(repository.save(subject), null);
    }

    @Transactional
    public SubjectResponse deactivate(Long id) {
        Subject subject = require(id);
        subject.setActive(false);
        return toResponse(repository.save(subject), null);
    }

    @Transactional
    public SubjectResponse activate(Long id) {
        Subject subject = require(id);
        subject.setActive(true);
        return toResponse(repository.save(subject), null);
    }

    Subject require(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Subject not found"));
    }

    private SubjectResponse toResponse(Subject subject, Long academicYearId) {
        List<SubjectClassAssignment> assignments = assignmentRepository.findBySubjectIdAndActiveTrue(subject.getId())
                .stream()
                .filter(a -> academicYearId == null
                        || a.getSchoolClass().getAcademicYear().getId().equals(academicYearId))
                .map(this::toAssignment)
                .toList();
        return new SubjectResponse(
                subject.getId(), subject.getCode(), subject.getName(),
                subject.getDescription(), subject.isActive(), assignments
        );
    }

    private SubjectClassAssignment toAssignment(ClassSubjectAssignment a) {
        return new SubjectClassAssignment(
                a.getSchoolClass().getId(),
                a.getSchoolClass().getName(),
                a.getCoefficient()
        );
    }
}
