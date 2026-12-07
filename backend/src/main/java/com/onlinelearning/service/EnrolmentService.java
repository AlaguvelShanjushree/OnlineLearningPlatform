package com.onlinelearning.service;

import com.onlinelearning.dto.EnrolmentDtos.EnrolmentDto;
import com.onlinelearning.dto.EnrolmentDtos.EnrolmentRequest;
import com.onlinelearning.entity.*;
import com.onlinelearning.exception.BusinessRuleException;
import com.onlinelearning.exception.DuplicateResourceException;
import com.onlinelearning.exception.ResourceNotFoundException;
import com.onlinelearning.repository.*;
import com.onlinelearning.security.SecurityUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class EnrolmentService {

    private final EnrolmentRepository enrolments;
    private final LearnerRepository learners;
    private final CourseRepository courses;
    private final CouponRepository coupons;
    private final PaymentRepository payments;
    private final LessonRepository lessons;
    private final OracleAnalyticsRepository analytics;
    private final CourseService courseService;

    public EnrolmentService(EnrolmentRepository enrolments,
                            LearnerRepository learners,
                            CourseRepository courses,
                            CouponRepository coupons,
                            PaymentRepository payments,
                            LessonRepository lessons,
                            OracleAnalyticsRepository analytics,
                            CourseService courseService) {
        this.enrolments = enrolments;
        this.learners = learners;
        this.courses = courses;
        this.coupons = coupons;
        this.payments = payments;
        this.lessons = lessons;
        this.analytics = analytics;
        this.courseService = courseService;
    }

    @Transactional
    public EnrolmentDto enrol(EnrolmentRequest request) {
        SecurityUtils.requireAdminOrSelfLearner(request.learnerId());

        Learner learner = learners.findById(request.learnerId())
                .orElseThrow(() -> new ResourceNotFoundException("Learner not found: " + request.learnerId()));
        if (!"ACTIVE".equalsIgnoreCase(learner.getStatus())) {
            throw new BusinessRuleException("Learner account is not active.");
        }

        if (enrolments.existsByLearnerIdAndCourseId(request.learnerId(), request.courseId())) {
            throw new DuplicateResourceException("Learner is already enrolled in this course.");
        }

        Course course = courses.findById(request.courseId())
                .orElseThrow(() -> new ResourceNotFoundException("Course not found: " + request.courseId()));
        if (!"ACTIVE".equalsIgnoreCase(course.getStatus())) {
            throw new BusinessRuleException("Course is not available for enrolment.");
        }
        if (lessons.countByCourseId(course.getId()) == 0) {
            throw new BusinessRuleException("This course does not have any published lessons available for enrolment.");
        }

        Coupon coupon = null;
        if (request.couponCode() != null && !request.couponCode().isBlank()) {
            coupon = coupons.findByCodeIgnoreCase(request.couponCode().trim())
                    .orElseThrow(() -> new ResourceNotFoundException("Coupon code not found: " + request.couponCode()));
        }

        BigDecimal original = course.getPrice();
        BigDecimal discount = coupon == null ? BigDecimal.ZERO :
                original.multiply(coupon.getDiscountPct())
                        .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        BigDecimal finalAmount = original.subtract(discount);

        // Coupon validation and TIMES_USED increment are enforced by Oracle trigger TRG_VALIDATE_COUPON on INSERT.
        Enrolment enrolment = new Enrolment();
        enrolment.setLearnerId(learner.getId());
        enrolment.setCourseId(course.getId());
        enrolment.setCouponId(coupon == null ? null : coupon.getId());
        enrolment.setEnrolledAt(Instant.now());
        enrolment.setStatus("ACTIVE");
        enrolment.setOriginalAmount(original);
        enrolment.setDiscountAmount(discount);
        enrolment.setFinalAmount(finalAmount);
        enrolment.setPaymentStatus("PAID");
        enrolment = enrolments.saveAndFlush(enrolment);

        Payment payment = new Payment();
        payment.setEnrolmentId(enrolment.getId());
        payment.setAmount(finalAmount);
        payment.setMethod(request.paymentMethod().toUpperCase());
        payment.setTransactionReference("TXN-" + enrolment.getId() + "-" + System.currentTimeMillis());
        payment.setStatus("SUCCESS");
        payment.setPaymentDate(Instant.now());
        payment.setRefundAmount(BigDecimal.ZERO);
        payments.save(payment);

        return toDto(enrolment, learner, course, BigDecimal.ZERO);
    }

    @Transactional(readOnly = true)
    public Page<EnrolmentDto> search(String status, String paymentStatus, Long courseId, Long learnerId, Pageable pageable) {
        String normStatus = (status == null || status.isBlank()) ? null : status.trim();
        String normPayment = (paymentStatus == null || paymentStatus.isBlank()) ? null : paymentStatus.trim();
        Page<Enrolment> page = enrolments.search(normStatus, normPayment, courseId, learnerId, pageable);
        return mapPage(page, false);
    }

    @Transactional(readOnly = true)
    public Page<EnrolmentDto> forLearner(Long learnerId, Pageable pageable) {
        SecurityUtils.requireAdminOrSelfLearner(learnerId);
        return mapPage(enrolments.findByLearnerId(learnerId, pageable), true);
    }

    @Transactional(readOnly = true)
    public List<EnrolmentDto> forCourse(Long courseId) {
        Course course = courses.findById(courseId)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found: " + courseId));
        courseService.enforceCourseOwnership(course);
        List<Enrolment> list = enrolments.findByCourseId(courseId);
        Map<Long, Learner> learnerMap = learners.findAllById(
                list.stream().map(Enrolment::getLearnerId).collect(Collectors.toSet()))
                .stream().collect(Collectors.toMap(Learner::getId, Function.identity()));
        return list.stream()
                .map(e -> toDto(e, learnerMap.get(e.getLearnerId()), course,
                        analytics.getCourseCompletionPercentage(e.getLearnerId(), course.getId())))
                .toList();
    }

    private Page<EnrolmentDto> mapPage(Page<Enrolment> page, boolean includeCompletion) {
        Map<Long, Learner> learnerMap = learners.findAllById(
                page.getContent().stream().map(Enrolment::getLearnerId).collect(Collectors.toSet()))
                .stream().collect(Collectors.toMap(Learner::getId, Function.identity()));
        Map<Long, Course> courseMap = courses.findAllById(
                page.getContent().stream().map(Enrolment::getCourseId).collect(Collectors.toSet()))
                .stream().collect(Collectors.toMap(Course::getId, Function.identity()));

        return page.map(e -> {
            BigDecimal pct = includeCompletion
                    ? analytics.getCourseCompletionPercentage(e.getLearnerId(), e.getCourseId())
                    : null;
            return toDto(e, learnerMap.get(e.getLearnerId()), courseMap.get(e.getCourseId()), pct);
        });
    }

    private EnrolmentDto toDto(Enrolment e, Learner l, Course c, BigDecimal completionPct) {
        String learnerName = l == null ? "Learner #" + e.getLearnerId() : l.getFirstName() + " " + l.getLastName();
        String courseTitle = c == null ? "Course #" + e.getCourseId() : c.getTitle();
        return new EnrolmentDto(
                e.getId(), e.getLearnerId(), learnerName,
                e.getCourseId(), courseTitle, e.getCouponId(),
                e.getEnrolledAt(), e.getStatus(),
                e.getOriginalAmount(), e.getDiscountAmount(), e.getFinalAmount(),
                e.getPaymentStatus(), completionPct
        );
    }
}
