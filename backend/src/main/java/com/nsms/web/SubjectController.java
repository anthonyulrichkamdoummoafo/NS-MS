package com.nsms.web;

import com.nsms.service.SubjectService;
import com.nsms.web.dto.Dtos.SubjectRequest;
import com.nsms.web.dto.Dtos.SubjectResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/subjects")
public class SubjectController {

    private final SubjectService service;

    public SubjectController(SubjectService service) {
        this.service = service;
    }

    @GetMapping
    public List<SubjectResponse> list(
            @RequestParam(required = false) Boolean active,
            @RequestParam(required = false) Long academicYearId
    ) {
        return service.list(active, academicYearId);
    }

    @GetMapping("/{id}")
    public SubjectResponse get(
            @PathVariable Long id,
            @RequestParam(required = false) Long academicYearId
    ) {
        return service.get(id, academicYearId);
    }

    @PostMapping
    public SubjectResponse create(@Valid @RequestBody SubjectRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    public SubjectResponse update(@PathVariable Long id, @Valid @RequestBody SubjectRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    public SubjectResponse deactivate(@PathVariable Long id) {
        return service.deactivate(id);
    }

    @PostMapping("/{id}/activate")
    public SubjectResponse activate(@PathVariable Long id) {
        return service.activate(id);
    }
}
