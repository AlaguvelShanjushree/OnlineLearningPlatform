package com.onlinelearning.controller;

import com.onlinelearning.dto.CatalogDtos.CouponDto;
import com.onlinelearning.dto.CatalogDtos.CouponRequest;
import com.onlinelearning.dto.CatalogDtos.CouponValidationDto;
import com.onlinelearning.service.CouponService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
public class CouponController {

    private final CouponService couponService;

    public CouponController(CouponService couponService) {
        this.couponService = couponService;
    }

    @GetMapping("/api/coupons/validate")
    public CouponValidationDto validate(@RequestParam String code, @RequestParam Long courseId) {
        return couponService.previewDiscount(code, courseId);
    }

    @GetMapping("/api/admin/coupons")
    @PreAuthorize("hasRole('ADMIN')")
    public Page<CouponDto> list(@PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return couponService.list(pageable);
    }

    @PostMapping("/api/admin/coupons")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<CouponDto> create(@Valid @RequestBody CouponRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(couponService.create(request));
    }

    @PutMapping("/api/admin/coupons/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public CouponDto update(@PathVariable Long id, @Valid @RequestBody CouponRequest request) {
        return couponService.update(id, request);
    }
}
