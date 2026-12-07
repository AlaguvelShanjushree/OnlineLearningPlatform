package com.onlinelearning.service;

import com.onlinelearning.dto.EnrolmentDtos.PaymentDto;
import com.onlinelearning.dto.EnrolmentDtos.RefundRequest;
import com.onlinelearning.entity.Course;
import com.onlinelearning.entity.Enrolment;
import com.onlinelearning.entity.Learner;
import com.onlinelearning.entity.Payment;
import com.onlinelearning.exception.BusinessRuleException;
import com.onlinelearning.exception.ResourceNotFoundException;
import com.onlinelearning.repository.CertificateRepository;
import com.onlinelearning.repository.CourseRepository;
import com.onlinelearning.repository.EnrolmentRepository;
import com.onlinelearning.repository.LearnerRepository;
import com.onlinelearning.repository.OracleAnalyticsRepository;
import com.onlinelearning.repository.PaymentRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class PaymentService {

    private final PaymentRepository payments;
    private final EnrolmentRepository enrolments;
    private final LearnerRepository learners;
    private final CourseRepository courses;
    private final CertificateRepository certificates;
    private final OracleAnalyticsRepository analytics;

    public PaymentService(PaymentRepository payments,
                          EnrolmentRepository enrolments,
                          LearnerRepository learners,
                          CourseRepository courses,
                          CertificateRepository certificates,
                          OracleAnalyticsRepository analytics) {
        this.payments = payments;
        this.enrolments = enrolments;
        this.learners = learners;
        this.courses = courses;
        this.certificates = certificates;
        this.analytics = analytics;
    }

    @Transactional(readOnly = true)
    public Page<PaymentDto> list(String status, Pageable pageable) {
        Page<Payment> page = (status == null || status.isBlank())
                ? payments.findAll(pageable)
                : payments.findByStatusIgnoreCase(status.trim(), pageable);

        Map<Long, Enrolment> enrolmentMap = enrolments.findAllById(
                page.getContent().stream().map(Payment::getEnrolmentId).collect(Collectors.toSet()))
                .stream().collect(Collectors.toMap(Enrolment::getId, Function.identity()));

        Map<Long, Learner> learnerMap = learners.findAllById(
                enrolmentMap.values().stream().map(Enrolment::getLearnerId).collect(Collectors.toSet()))
                .stream().collect(Collectors.toMap(Learner::getId, Function.identity()));

        Map<Long, Course> courseMap = courses.findAllById(
                enrolmentMap.values().stream().map(Enrolment::getCourseId).collect(Collectors.toSet()))
                .stream().collect(Collectors.toMap(Course::getId, Function.identity()));

        return page.map(p -> {
            Enrolment e = enrolmentMap.get(p.getEnrolmentId());
            Learner l = e == null ? null : learnerMap.get(e.getLearnerId());
            Course c = e == null ? null : courseMap.get(e.getCourseId());
            boolean certIssued = e != null
                    && certificates.findByLearnerIdAndCourseId(e.getLearnerId(), e.getCourseId()).isPresent();
            return toDto(p, e, l, c, certIssued);
        });
    }

    @Transactional(readOnly = true)
    public PaymentDto get(Long id) {
        Payment p = payments.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found: " + id));
        Enrolment e = enrolments.findById(p.getEnrolmentId()).orElse(null);
        Learner l = e == null ? null : learners.findById(e.getLearnerId()).orElse(null);
        Course c = e == null ? null : courses.findById(e.getCourseId()).orElse(null);
        boolean certIssued = e != null
                && certificates.findByLearnerIdAndCourseId(e.getLearnerId(), e.getCourseId()).isPresent();
        return toDto(p, e, l, c, certIssued);
    }

    @Transactional
    public PaymentDto refund(Long paymentId, RefundRequest request) {
        Payment payment = payments.findById(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found: " + paymentId));

        if (!"SUCCESS".equalsIgnoreCase(payment.getStatus())) {
            throw new BusinessRuleException("Only SUCCESS payments can be refunded.");
        }
        if (request.refundAmount().compareTo(payment.getAmount()) > 0) {
            throw new BusinessRuleException("Refund amount cannot exceed original payment amount (" + payment.getAmount() + ").");
        }

        Enrolment enrolment = enrolments.findById(payment.getEnrolmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Enrolment not found: " + payment.getEnrolmentId()));

        boolean hasCertificate = certificates
                .findByLearnerIdAndCourseId(enrolment.getLearnerId(), enrolment.getCourseId())
                .isPresent();
        BigDecimal completionPct = analytics.getCourseCompletionPercentage(enrolment.getLearnerId(), enrolment.getCourseId());
        boolean isCompletedCourse = "COMPLETED".equalsIgnoreCase(enrolment.getStatus())
                || completionPct.compareTo(BigDecimal.valueOf(100)) >= 0;
        boolean isFullRefund = request.refundAmount().compareTo(payment.getAmount()) == 0;

        if ((isCompletedCourse || hasCertificate) && isFullRefund) {
            throw new BusinessRuleException(
                    "Full refund is not permitted after course completion or certificate issuance. "
                    + "Only partial fee adjustments are allowed unless formal certificate revocation is approved."
            );
        }

        payment.setRefundAmount(request.refundAmount());
        payment.setRefundDate(Instant.now());
        payment.setStatus("REFUNDED");
        Payment savedPayment = payments.save(payment);

        enrolment.setPaymentStatus("REFUNDED");
        if (!isCompletedCourse && !hasCertificate && isFullRefund) {
            // Incomplete course with a 100% refund revokes enrolment access so no certificate can be earned.
            enrolment.setStatus("CANCELLED");
        }
        Enrolment savedEnrolment = enrolments.save(enrolment);

        Learner l = learners.findById(savedEnrolment.getLearnerId()).orElse(null);
        Course c = courses.findById(savedEnrolment.getCourseId()).orElse(null);
        return toDto(savedPayment, savedEnrolment, l, c, hasCertificate);
    }

    private PaymentDto toDto(Payment p, Enrolment e, Learner l, Course c, boolean certificateIssued) {
        String learnerName = l == null ? null : l.getFirstName() + " " + l.getLastName();
        String courseTitle = c == null ? null : c.getTitle();
        String enrolmentStatus = e == null ? null : e.getStatus();
        return new PaymentDto(
                p.getId(), p.getEnrolmentId(), learnerName, courseTitle,
                p.getAmount(), p.getMethod(), p.getTransactionReference(),
                p.getStatus(), p.getPaymentDate(), p.getRefundAmount(), p.getRefundDate(),
                enrolmentStatus, certificateIssued
        );
    }
}
