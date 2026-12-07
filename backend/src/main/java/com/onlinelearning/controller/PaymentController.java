package com.onlinelearning.controller;

import com.onlinelearning.dto.EnrolmentDtos.PaymentDto;
import com.onlinelearning.dto.EnrolmentDtos.RefundRequest;
import com.onlinelearning.service.PaymentService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/payments")
@PreAuthorize("hasRole('ADMIN')")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @GetMapping
    public Page<PaymentDto> list(@RequestParam(required = false) String status,
                                 @PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return paymentService.list(status, pageable);
    }

    @GetMapping("/{id}")
    public PaymentDto get(@PathVariable Long id) {
        return paymentService.get(id);
    }

    @PutMapping("/{id}/refund")
    public PaymentDto refund(@PathVariable Long id, @Valid @RequestBody RefundRequest request) {
        return paymentService.refund(id, request);
    }
}
