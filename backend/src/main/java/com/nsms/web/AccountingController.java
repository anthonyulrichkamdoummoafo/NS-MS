package com.nsms.web;

import com.nsms.service.FeeService;
import com.nsms.service.ReceiptService;
import com.nsms.web.dto.Dtos.*;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/accounting")
public class AccountingController {

    private final FeeService feeService;
    private final ReceiptService receiptService;

    private final com.nsms.service.OldFeeService oldFees;

    public AccountingController(FeeService feeService, ReceiptService receiptService,
                                com.nsms.service.OldFeeService oldFees) {
        this.oldFees = oldFees;
        this.feeService = feeService;
        this.receiptService = receiptService;
    }

    @GetMapping("/categories")
    public List<FeeCategoryResponse> categories() {
        return feeService.categories();
    }

    @GetMapping("/structures")
    public List<FeeStructureResponse> structures(
            @RequestParam Long academicYearId,
            @RequestParam(required = false) Long schoolClassId
    ) {
        if (schoolClassId != null) {
            return feeService.structuresForClass(academicYearId, schoolClassId);
        }
        return feeService.structures(academicYearId);
    }

    @PutMapping("/structures/class-fee")
    public FeeStructureResponse upsertClassFee(@Valid @RequestBody ClassFeeUpsertRequest request) {
        var saved = feeService.upsertClassFee(request);
        oldFees.apply(request.schoolClassId()); // Old pupils keep the Old fee
        return saved;
    }

    @GetMapping("/accounts")
    public List<StudentAccountResponse> accounts(@RequestParam Long academicYearId) {
        return feeService.accountsForYear(academicYearId);
    }

    @GetMapping("/students/{studentId}/account")
    public StudentAccountResponse account(@PathVariable Long studentId, @RequestParam Long academicYearId) {
        return feeService.account(studentId, academicYearId);
    }

    @PostMapping("/payments")
    @ResponseStatus(HttpStatus.CREATED)
    public PaymentResponse pay(@Valid @RequestBody PaymentRequest request, Authentication auth) {
        String key = request.requestKey();
        if (key == null || key.isBlank() || key.length() > 64) {
            throw new com.nsms.error.ApiException(HttpStatus.BAD_REQUEST,
                    "Refresh the page, then record the payment again");
        }
        var earlier = feeService.repeatOf(request);
        if (earlier.isPresent()) return earlier.get();
        var owed = feeService.balance(request.studentId(), request.academicYearId(), request.feeCategoryId());
        if (!Boolean.TRUE.equals(request.confirmOverpayment()) && request.amount().compareTo(owed) > 0) {
            throw new com.nsms.error.ApiException(HttpStatus.CONFLICT,
                    "More than the balance: " + owed.max(java.math.BigDecimal.ZERO).toPlainString()
                            + " XAF is left to pay for this fee.");
        }
        try {
            return feeService.recordPayment(request, auth != null ? auth.getName() : "system");
        } catch (org.springframework.dao.DataIntegrityViolationException e) {
            // Another copy of this request was saved a moment ago: the database allows one.
            return feeService.repeatOf(request).orElseThrow(() -> e);
        }
    }

    @PostMapping("/payments/{paymentId}/cancel")
    public PaymentResponse cancel(@PathVariable Long paymentId,
                                  @Valid @RequestBody com.nsms.web.dto.Dtos.CancelRequest request,
                                  Authentication auth) {
        return feeService.cancel(paymentId, request.reason(), auth.getName());
    }

    @PostMapping("/charges")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> charge(
            @RequestParam Long studentId,
            @RequestParam Long academicYearId,
            @RequestParam Long feeCategoryId,
            @RequestParam BigDecimal amount,
            @RequestParam(required = false) String label
    ) {
        var charge = feeService.addCharge(studentId, academicYearId, feeCategoryId, label, amount);
        return Map.of("id", charge.getId(), "label", charge.getLabel(), "amountDue", charge.getAmountDue());
    }

    @GetMapping("/payments/{paymentId}/receipt.pdf")
    public ResponseEntity<byte[]> paymentReceipt(@PathVariable Long paymentId) {
        byte[] pdf = receiptService.receiptForPayment(paymentId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=receipt-" + paymentId + ".pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    @GetMapping("/students/{studentId}/receipts.pdf")
    public ResponseEntity<byte[]> studentReceipts(
            @PathVariable Long studentId,
            @RequestParam(required = false) Long academicYearId
    ) {
        byte[] pdf = receiptService.receiptsForStudent(studentId, academicYearId);
        String name = academicYearId == null
                ? "receipts-student-" + studentId + ".pdf"
                : "receipts-student-" + studentId + "-year-" + academicYearId + ".pdf";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + name)
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }
}

