package com.nsms.web;

import com.nsms.error.ApiException;
import com.nsms.service.AcademicYearService;
import com.nsms.service.SchoolClassService;
import com.nsms.web.dto.Dtos.AcademicYearRequest;
import com.nsms.web.dto.Dtos.AcademicYearResponse;
import com.nsms.web.dto.Dtos.YearDetailResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/academic-years")
public class AcademicYearController {

    private final AcademicYearService service;
    private final SchoolClassService schoolClassService;

    public AcademicYearController(AcademicYearService service, SchoolClassService schoolClassService) {
        this.service = service;
        this.schoolClassService = schoolClassService;
    }

    @GetMapping
    public List<AcademicYearResponse> list() {
        return service.list();
    }

    @GetMapping("/{id}")
    public YearDetailResponse detail(@PathVariable Long id) {
        AcademicYearResponse year = service.list().stream()
                .filter(y -> y.id().equals(id))
                .findFirst()
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Academic year not found"));
        return new YearDetailResponse(year, schoolClassService.list(id));
    }

    @PostMapping
    public AcademicYearResponse create(@Valid @RequestBody AcademicYearRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    public AcademicYearResponse update(@PathVariable Long id, @Valid @RequestBody AcademicYearRequest request) {
        return service.update(id, request);
    }
}
