package com.onlinelearning.service;

import com.onlinelearning.dto.CatalogDtos.CouponDto;
import com.onlinelearning.dto.CatalogDtos.CouponRequest;
import com.onlinelearning.dto.CatalogDtos.CouponValidationDto;
import com.onlinelearning.entity.Coupon;
import com.onlinelearning.entity.Course;
import com.onlinelearning.exception.BusinessRuleException;
import com.onlinelearning.exception.DuplicateResourceException;
import com.onlinelearning.exception.ResourceNotFoundException;
import com.onlinelearning.repository.CouponRepository;
import com.onlinelearning.repository.CourseRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

@Service
public class CouponService {

    private final CouponRepository coupons;
    private final CourseRepository courses;

    public CouponService(CouponRepository coupons, CourseRepository courses) {
        this.coupons = coupons;
        this.courses = courses;
    }

    @Transactional(readOnly = true)
    public Page<CouponDto> list(Pageable pageable) {
        return coupons.findAll(pageable).map(this::toDto);
    }

    @Transactional
    public CouponDto create(CouponRequest request) {
        String code = request.code().trim().toUpperCase();
        if (coupons.findByCodeIgnoreCase(code).isPresent()) {
            throw new DuplicateResourceException("Coupon code already exists: " + code);
        }
        if (request.validUntil().isBefore(request.validFrom())) {
            throw new BusinessRuleException("Valid until date must be on or after valid from date.");
        }
        Coupon coupon = new Coupon();
        coupon.setCode(code);
        coupon.setDiscountPct(request.discountPct());
        coupon.setValidFrom(request.validFrom());
        coupon.setValidUntil(request.validUntil());
        coupon.setUsageLimit(request.usageLimit());
        coupon.setTimesUsed(0);
        coupon.setSingleUse(request.singleUse() == null ? "Y" : request.singleUse().toUpperCase());
        coupon.setStatus(request.status() == null ? "ACTIVE" : request.status().toUpperCase());
        return toDto(coupons.save(coupon));
    }

    @Transactional
    public CouponDto update(Long id, CouponRequest request) {
        Coupon coupon = coupons.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Coupon not found: " + id));
        String code = request.code().trim().toUpperCase();
        coupons.findByCodeIgnoreCase(code).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw new DuplicateResourceException("Coupon code already exists: " + code);
            }
        });
        if (request.validUntil().isBefore(request.validFrom())) {
            throw new BusinessRuleException("Valid until date must be on or after valid from date.");
        }
        if (request.usageLimit() < coupon.getTimesUsed()) {
            throw new BusinessRuleException("Usage limit cannot be less than times already used (" + coupon.getTimesUsed() + ").");
        }
        coupon.setCode(code);
        coupon.setDiscountPct(request.discountPct());
        coupon.setValidFrom(request.validFrom());
        coupon.setValidUntil(request.validUntil());
        coupon.setUsageLimit(request.usageLimit());
        if (request.singleUse() != null) coupon.setSingleUse(request.singleUse().toUpperCase());
        if (request.status() != null) coupon.setStatus(request.status().toUpperCase());
        return toDto(coupons.save(coupon));
    }

    @Transactional(readOnly = true)
    public CouponValidationDto previewDiscount(String code, Long courseId) {
        Course course = courses.findById(courseId)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found: " + courseId));
        Coupon coupon = coupons.findByCodeIgnoreCase(code.trim())
                .orElseThrow(() -> new ResourceNotFoundException("Coupon code not found: " + code));

        LocalDate today = LocalDate.now();
        String reason = null;
        if (!"ACTIVE".equalsIgnoreCase(coupon.getStatus())) {
            reason = "Coupon is inactive.";
        } else if (today.isBefore(coupon.getValidFrom()) || today.isAfter(coupon.getValidUntil())) {
            reason = "Coupon is expired or not yet valid.";
        } else if (coupon.getTimesUsed() >= coupon.getUsageLimit()) {
            reason = "Coupon usage limit has been exceeded.";
        } else if ("Y".equalsIgnoreCase(coupon.getSingleUse()) && coupon.getTimesUsed() >= 1) {
            reason = "Single-use coupon has already been used.";
        }

        if (reason != null) {
            return new CouponValidationDto(false, coupon.getCode(), coupon.getDiscountPct(),
                    BigDecimal.ZERO, course.getPrice(), reason);
        }
        BigDecimal discount = course.getPrice()
                .multiply(coupon.getDiscountPct())
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        BigDecimal finalAmount = course.getPrice().subtract(discount);
        return new CouponValidationDto(true, coupon.getCode(), coupon.getDiscountPct(),
                discount, finalAmount, "Coupon is valid.");
    }

    private CouponDto toDto(Coupon c) {
        return new CouponDto(
                c.getId(), c.getCode(), c.getDiscountPct(),
                c.getValidFrom(), c.getValidUntil(),
                c.getUsageLimit(), c.getTimesUsed(), c.getSingleUse(), c.getStatus()
        );
    }
}
