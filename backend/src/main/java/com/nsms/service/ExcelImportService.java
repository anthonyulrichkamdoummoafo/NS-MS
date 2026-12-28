package com.nsms.service;

import com.nsms.domain.*;
import com.nsms.error.ApiException;
import com.nsms.repository.*;
import com.nsms.web.dto.Dtos.ImportResult;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;
import java.util.Locale;
import java.util.Map;

@Service
public class ExcelImportService {

    private final AcademicYearRepository academicYearRepository;
    private final SchoolClassRepository schoolClassRepository;
    private final StudentRepository studentRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final PersonNumberGenerator personNumberGenerator;
    private final FeeService feeService;
    private final FeeCategoryRepository feeCategoryRepository;
    private final Path excelDir;

    private final OldFeeService oldFees;

    public ExcelImportService(
            AcademicYearRepository academicYearRepository,
            SchoolClassRepository schoolClassRepository,
            StudentRepository studentRepository,
            EnrollmentRepository enrollmentRepository,
            PersonNumberGenerator personNumberGenerator,
            FeeService feeService,
            FeeCategoryRepository feeCategoryRepository,
            @Value("${nsms.import.excel-dir}") String excelDir,
            OldFeeService oldFees) {
        this.oldFees = oldFees;
        this.academicYearRepository = academicYearRepository;
        this.schoolClassRepository = schoolClassRepository;
        this.studentRepository = studentRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.personNumberGenerator = personNumberGenerator;
        this.feeService = feeService;
        this.feeCategoryRepository = feeCategoryRepository;
        this.excelDir = Path.of(excelDir);
    }

    @Transactional
    public ImportResult importAll() {
        AcademicYear year = academicYearRepository.findByActiveTrue()
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "No active academic year"));
        Map<String, SchoolClass> classByName = new HashMap<>();
        schoolClassRepository.findByAcademicYearIdOrderByNameAsc(year.getId())
                .forEach(c -> classByName.put(normalize(c.getName()), c));

        if (!Files.isDirectory(excelDir)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Excel directory not found: " + excelDir);
        }

        int imported = 0;
        int skipped = 0;
        int payments = 0;

        try (DirectoryStream<Path> stream = Files.newDirectoryStream(excelDir, "*.xlsx")) {
            for (Path file : stream) {
                String className = classNameFromFile(file.getFileName().toString());
                SchoolClass schoolClass = classByName.get(normalize(className));
                if (schoolClass == null) {
                    skipped++;
                    continue;
                }
                int[] counts = importFile(file, year, schoolClass);
                imported += counts[0];
                skipped += counts[1];
                payments += counts[2];
            }
        } catch (ApiException ex) {
            throw ex;
        } catch (Exception ex) {
            LoggerFactory.getLogger(ExcelImportService.class).error("Excel import failed", ex);
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Import failed. See the server log.");
        }

        return new ImportResult(imported, skipped, payments,
                "Imported pupils from " + excelDir + " for " + year.getCode());
    }

    private int[] importFile(Path file, AcademicYear year, SchoolClass schoolClass) throws Exception {
        int imported = 0;
        int skipped = 0;
        int payments = 0;
        FeeCategory tuition = feeCategoryRepository.findByCode("TUITION")
                .orElseThrow(() -> new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "TUITION missing"));

        try (InputStream in = Files.newInputStream(file); Workbook workbook = new XSSFWorkbook(in)) {
            Sheet sheet = workbook.getSheet("Records");
            if (sheet == null) sheet = workbook.getSheetAt(0);
            boolean headerSeen = false;
            // Names already enrolled in this class, so importing the same file twice adds nothing.
            Set<String> known = new HashSet<>();
            studentRepository.search(year.getId(), schoolClass.getId(), null)
                    .forEach(s -> known.add(nameKey(s.getFirstName().equalsIgnoreCase(s.getLastName())
                            ? s.getFirstName()
                            : s.getFirstName() + " " + s.getLastName())));
            for (Row row : sheet) {
                String name = cellString(row.getCell(1));
                if (name == null || name.isBlank()) continue;
                if ("Pupil name".equalsIgnoreCase(name.trim())) {
                    headerSeen = true;
                    continue;
                }
                if (!headerSeen && row.getRowNum() < 6) continue;

                if (!known.add(nameKey(name))) {
                    skipped++;
                    continue;
                }

                String[] parts = splitName(name);
                Student student = new Student();
                student.setStudentNumber(personNumberGenerator.allocatePupil(
                    schoolClass.getGradeLevel().getCode(), year.getStartYear()));
                student.setFirstName(parts[0]);
                student.setLastName(parts[1]);
                student = studentRepository.save(student);

                Enrollment enrollment = new Enrollment();
                enrollment.setStudent(student);
                enrollment.setSchoolClass(schoolClass);
                enrollment.setAcademicYear(year);
                enrollment.setStatus(EnrollmentStatus.ACTIVE);
                enrollmentRepository.save(enrollment);

                feeService.ensureTuitionCharge(student, year, schoolClass);
                if (cellString(row.getCell(2)).toLowerCase(Locale.ROOT).startsWith("old")) {
                    oldFees.markOld(student.getId(), schoolClass.getId(), true);
                    oldFees.apply(schoolClass.getId());
                }

                BigDecimal paid = BigDecimal.ZERO;
                for (int col = 3; col <= 7; col++) {
                    BigDecimal amount = cellDecimal(row.getCell(col));
                    if (amount != null && amount.compareTo(BigDecimal.ZERO) > 0) {
                        paid = paid.add(amount);
                    }
                }
                if (paid.compareTo(BigDecimal.ZERO) > 0) {
                    feeService.recordPayment(
                            new com.nsms.web.dto.Dtos.PaymentRequest(
                                    student.getId(), year.getId(), tuition.getId(), paid, "CASH",
                                    "Imported from " + file.getFileName()),
                            "excel-import");
                    payments++;
                }
                imported++;
            }
        }
        return new int[]{imported, skipped, payments};
    }

    /** Case, spacing and word order do not matter: "NGONO Marie" equals "Marie  Ngono". */
    private static String nameKey(String name) {
        String[] words = name.trim().toLowerCase(Locale.ROOT).split("\\s+");
        Arrays.sort(words);
        return String.join(" ", words);
    }

    private static String[] splitName(String full) {
        String cleaned = full.trim().replaceAll("\\s+", " ");
        int idx = cleaned.indexOf(' ');
        if (idx < 0) return new String[]{cleaned, cleaned};
        return new String[]{cleaned.substring(0, idx), cleaned.substring(idx + 1)};
    }

    private static String classNameFromFile(String filename) {
        String base = filename.replace(".xlsx", "").replace(".XLSX", "");
        return base.trim();
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    private static String cellString(Cell cell) {
        if (cell == null) return null;
        return switch (cell.getCellType()) {
            case STRING -> cell.getStringCellValue();
            case NUMERIC -> String.valueOf((long) cell.getNumericCellValue());
            default -> null;
        };
    }

    private static BigDecimal cellDecimal(Cell cell) {
        if (cell == null) return null;
        return switch (cell.getCellType()) {
            case NUMERIC -> BigDecimal.valueOf(cell.getNumericCellValue());
            case STRING -> {
                String raw = cell.getStringCellValue().replaceAll("[^0-9.]", "");
                if (raw.isBlank()) yield null;
                yield new BigDecimal(raw);
            }
            default -> null;
        };
    }
}
