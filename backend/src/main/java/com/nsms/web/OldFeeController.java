package com.nsms.web;

import com.nsms.service.OldFeeService;
import java.math.BigDecimal;
import java.util.Set;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/accounting/old-fees/{classId}")
public class OldFeeController {

    public record Save(BigDecimal oldFee, Set<Long> oldPupilIds) {}

    private final OldFeeService fees;

    public OldFeeController(OldFeeService fees) {
        this.fees = fees;
    }

    @GetMapping
    public OldFeeService.ClassFees get(@PathVariable Long classId) {
        return fees.get(classId);
    }

    @PutMapping
    public OldFeeService.ClassFees save(@PathVariable Long classId, @RequestBody Save body) {
        return fees.save(classId, body.oldFee(), body.oldPupilIds() == null ? Set.of() : body.oldPupilIds());
    }
}
