package com.nsms.web;

import com.nsms.repository.GradeLevelRepository;
import com.nsms.web.dto.Dtos.GradeLevelResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/grade-levels")
public class GradeLevelController {

    private final GradeLevelRepository repository;

    public GradeLevelController(GradeLevelRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public List<GradeLevelResponse> list() {
        return repository.findAllByOrderBySortOrderAsc().stream()
                .map(g -> new GradeLevelResponse(g.getId(), g.getCode(), g.getName(), g.getSortOrder()))
                .toList();
    }
}
