package com.nsms.web;

import com.nsms.service.TeacherService;
import com.nsms.web.dto.Dtos.*;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/teachers")
public class TeacherController {

    private final TeacherService service;

    public TeacherController(TeacherService service) {
        this.service = service;
    }

    @GetMapping
    public List<TeacherResponse> list(
            @RequestParam(required = false) Long academicYearId,
            @RequestParam(required = false) Long classId,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Boolean active
    ) {
        return service.list(academicYearId, classId, q, active);
    }

    @GetMapping("/{id}")
    public TeacherDetailResponse get(
            @PathVariable Long id,
            @RequestParam(required = false) Long academicYearId
    ) {
        return service.get(id, academicYearId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TeacherResponse create(@Valid @RequestBody TeacherRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    public TeacherResponse update(@PathVariable Long id, @Valid @RequestBody TeacherRequest request) {
        return service.update(id, request);
    }

    @PostMapping("/assignments")
    @ResponseStatus(HttpStatus.CREATED)
    public TeachingAssignmentResponse assign(@Valid @RequestBody TeachingAssignmentRequest request) {
        return service.assign(request);
    }
}
