package com.nsms.service;

import com.nsms.domain.AcademicYear;
import com.nsms.error.ApiException;
import com.nsms.repository.AcademicYearRepository;
import com.nsms.web.dto.Dtos.AcademicYearRequest;
import com.nsms.web.dto.Dtos.AcademicYearResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AcademicYearService {

    private final AcademicYearRepository repository;

    public AcademicYearService(AcademicYearRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<AcademicYearResponse> list() {
        return repository.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional
    public AcademicYearResponse create(AcademicYearRequest request) {
        if (repository.existsByCode(request.code())) {
            throw new ApiException(HttpStatus.CONFLICT, "Academic year code already exists");
        }
        AcademicYear year = new AcademicYear();
        apply(year, request);
        if (request.active()) {
            deactivateOthers();
        }
        return toResponse(repository.save(year));
    }

    @Transactional
    public AcademicYearResponse update(Long id, AcademicYearRequest request) {
        AcademicYear year = repository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Academic year not found"));
        apply(year, request);
        if (request.active()) {
            deactivateOthersExcept(id);
        }
        return toResponse(repository.save(year));
    }

    private void deactivateOthers() {
        repository.findAll().forEach(y -> {
            if (y.isActive()) {
                y.setActive(false);
            }
        });
    }

    private void deactivateOthersExcept(Long id) {
        repository.findAll().forEach(y -> {
            if (y.isActive() && !y.getId().equals(id)) {
                y.setActive(false);
            }
        });
    }

    private void apply(AcademicYear year, AcademicYearRequest request) {
        year.setCode(request.code());
        year.setStartYear(request.startYear());
        year.setEndYear(request.endYear());
        year.setLabel(request.label());
        year.setStartDate(request.startDate());
        year.setEndDate(request.endDate());
        year.setActive(request.active());
    }

    private AcademicYearResponse toResponse(AcademicYear year) {
        return new AcademicYearResponse(
                year.getId(), year.getCode(), year.getStartYear(), year.getEndYear(),
                year.getLabel(), year.getStartDate(), year.getEndDate(), year.isActive()
        );
    }
}
