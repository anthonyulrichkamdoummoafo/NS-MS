package com.nsms.web;

import com.nsms.service.ReportService;
import java.time.YearMonth;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/accounting/reports")
public class ReportController {

    private final ReportService reports;

    public ReportController(ReportService reports) {
        this.reports = reports;
    }

    @GetMapping
    public List<ReportService.Ready> ready() {
        return reports.ready();
    }

    @GetMapping("/{month}")
    public ReportService.Report report(@PathVariable @DateTimeFormat(pattern = "yyyy-MM") YearMonth month) {
        return reports.report(month);
    }
}
