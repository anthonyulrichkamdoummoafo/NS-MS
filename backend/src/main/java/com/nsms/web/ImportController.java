package com.nsms.web;

import com.nsms.service.ExcelImportService;
import com.nsms.web.dto.Dtos.ImportResult;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/import")
public class ImportController {

    private final ExcelImportService excelImportService;

    public ImportController(ExcelImportService excelImportService) {
        this.excelImportService = excelImportService;
    }

    @PostMapping("/excel-pupils")
    public ImportResult importPupils() {
        return excelImportService.importAll();
    }
}
