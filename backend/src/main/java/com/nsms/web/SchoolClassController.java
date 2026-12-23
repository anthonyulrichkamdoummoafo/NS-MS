package com.nsms.web;

import com.nsms.service.ClassSubjectService;
import com.nsms.service.SchoolClassService;
import com.nsms.web.dto.Dtos.*;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/classes")
public class SchoolClassController {

    private final SchoolClassService schoolClassService;
    private final ClassSubjectService classSubjectService;

    public SchoolClassController(SchoolClassService schoolClassService, ClassSubjectService classSubjectService) {
        this.schoolClassService = schoolClassService;
        this.classSubjectService = classSubjectService;
    }

    @GetMapping
    public List<SchoolClassResponse> list(@RequestParam(required = false) Long academicYearId) {
        return schoolClassService.list(academicYearId);
    }

    @GetMapping("/{classId}")
    public ClassDetailResponse get(@PathVariable Long classId) {
        return schoolClassService.get(classId);
    }

    @PostMapping
    public SchoolClassResponse create(@Valid @RequestBody SchoolClassRequest request) {
        return schoolClassService.create(request);
    }

    @PutMapping("/{classId}")
    public SchoolClassResponse update(@PathVariable Long classId, @Valid @RequestBody SchoolClassRequest request) {
        return schoolClassService.update(classId, request);
    }

    @GetMapping("/{classId}/subjects")
    public List<ClassSubjectResponse> listSubjects(@PathVariable Long classId) {
        return classSubjectService.listForClass(classId);
    }

    @PostMapping("/{classId}/subjects")
    public ClassSubjectResponse assignSubject(
            @PathVariable Long classId,
            @Valid @RequestBody ClassSubjectRequest request
    ) {
        return classSubjectService.assign(classId, request);
    }

    @PutMapping("/{classId}/subjects/{subjectId}")
    public ClassSubjectResponse updateCoefficient(
            @PathVariable Long classId,
            @PathVariable Long subjectId,
            @Valid @RequestBody ClassSubjectCoefficientRequest request
    ) {
        return classSubjectService.updateCoefficient(classId, subjectId, request);
    }

    @DeleteMapping("/{classId}/subjects/{subjectId}")
    public void removeSubject(@PathVariable Long classId, @PathVariable Long subjectId) {
        classSubjectService.remove(classId, subjectId);
    }
}
