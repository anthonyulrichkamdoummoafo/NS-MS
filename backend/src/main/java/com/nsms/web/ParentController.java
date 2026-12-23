package com.nsms.web;

import com.nsms.service.ParentService;
import com.nsms.web.dto.Dtos.ParentCreateRequest;
import com.nsms.web.dto.Dtos.ParentDetailResponse;
import com.nsms.web.dto.Dtos.ParentResponse;
import com.nsms.web.dto.Dtos.ParentUpdateRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/parents")
public class ParentController {

    private final ParentService parentService;

    public ParentController(ParentService parentService) {
        this.parentService = parentService;
    }

    @GetMapping
    public List<ParentResponse> list(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Long academicYearId,
            @RequestParam(required = false) Long classId
    ) {
        return parentService.list(q, academicYearId, classId);
    }

    @GetMapping("/{id}")
    public ParentDetailResponse get(@PathVariable Long id) {
        return parentService.get(id);
    }

    @GetMapping("/by-number/{parentNumber}")
    public ParentDetailResponse byNumber(@PathVariable String parentNumber) {
        return parentService.getByNumber(parentNumber);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ParentDetailResponse create(@Valid @RequestBody ParentCreateRequest request) {
        return parentService.create(request);
    }

    @PutMapping("/{id}")
    public ParentDetailResponse update(@PathVariable Long id, @Valid @RequestBody ParentUpdateRequest request) {
        return parentService.update(id, request);
    }
}
