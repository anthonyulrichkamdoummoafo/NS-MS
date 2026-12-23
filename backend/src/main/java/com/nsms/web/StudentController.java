package com.nsms.web;

import com.nsms.service.PaymentEmailService;
import com.nsms.service.StudentService;
import com.nsms.service.StudentTimelineService;
import com.nsms.web.dto.Dtos.*;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/students")
public class StudentController {

    private final StudentService service;
    private final StudentTimelineService timelineService;
    private final PaymentEmailService paymentEmailService;

    public StudentController(
            StudentService service,
            StudentTimelineService timelineService,
            PaymentEmailService paymentEmailService
    ) {
        this.service = service;
        this.timelineService = timelineService;
        this.paymentEmailService = paymentEmailService;
    }

    @GetMapping
    public List<StudentResponse> list(
            @RequestParam(required = false) Long academicYearId,
            @RequestParam(required = false) Long classId,
            @RequestParam(required = false) String q
    ) {
        return service.list(academicYearId, classId, q);
    }

    @GetMapping("/{id}")
    public StudentResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @GetMapping("/{id}/timeline")
    public StudentTimelineResponse timeline(@PathVariable Long id) {
        return timelineService.timeline(id);
    }

    @PostMapping("/{id}/notify-payment")
    public Map<String, String> notifyPayment(@PathVariable Long id, @RequestParam Long academicYearId) {
        return Map.of("message", paymentEmailService.notifyParents(id, academicYearId));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public StudentResponse create(@Valid @RequestBody StudentCreateRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    public StudentResponse update(@PathVariable Long id, @Valid @RequestBody StudentUpdateRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
