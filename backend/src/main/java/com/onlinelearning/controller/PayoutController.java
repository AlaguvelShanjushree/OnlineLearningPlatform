
package com.onlinelearning.controller;

import com.onlinelearning.dto.PayoutDtos.*;
import com.onlinelearning.service.PayoutService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/payouts")
public class PayoutController {

    private final PayoutService payoutService;

    public PayoutController(PayoutService payoutService) {
        this.payoutService = payoutService;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public Page<PayoutDto> list(
            @RequestParam(required = false) String status,
            @PageableDefault(size = 20, sort = "payoutMonth") Pageable pageable) {
        return payoutService.list(status, pageable);
    }

    @GetMapping("/details")
    @PreAuthorize("hasRole('ADMIN')")
    public List<Map<String, Object>> detailsView() {
        return payoutService.detailsView();
    }

    @GetMapping("/instructor/{instructorId}")
    @PreAuthorize("hasAnyRole('ADMIN','INSTRUCTOR')")
    public Page<PayoutDto> forInstructor(
            @PathVariable Long instructorId,
            @PageableDefault(size = 20, sort = "payoutMonth") Pageable pageable) {
        return payoutService.forInstructor(instructorId, pageable);
    }

    // Get payout adjustments for one instructor.
    @GetMapping("/instructor/{instructorId}/adjustments")
    @PreAuthorize("hasAnyRole('ADMIN','INSTRUCTOR')")
    public List<Map<String, Object>> adjustmentsForInstructor(
            @PathVariable Long instructorId) {
        return payoutService.adjustmentsForInstructor(instructorId);
    }

    @GetMapping("/preview")
    @PreAuthorize("hasRole('ADMIN')")
    public List<PayoutPreviewRow> preview(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate month) {
        return payoutService.previewMonthlyPayout(
                month == null ? LocalDate.now() : month
        );
    }

    @PostMapping("/generate")
    @PreAuthorize("hasRole('ADMIN')")
    public PayoutGenerationResult generate(
            @Valid @RequestBody GeneratePayoutRequest request) {
        return payoutService.generateMonthlyPayout(request.payoutMonth());
    }

    @PutMapping({"/{id}/mark-paid", "/{id}/paid"})
    @PreAuthorize("hasRole('ADMIN')")
    public PayoutDto markPaid(@PathVariable Long id) {
        return payoutService.markPaid(id);
    }
}
