package com.onlinelearning.service;

import com.onlinelearning.dto.LearningDtos.CertificateDto;
import com.onlinelearning.entity.Certificate;
import com.onlinelearning.entity.Course;
import com.onlinelearning.entity.Enrolment;
import com.onlinelearning.entity.Learner;
import com.onlinelearning.entity.Payment;
import com.onlinelearning.exception.ResourceNotFoundException;
import com.onlinelearning.repository.CertificateRepository;
import com.onlinelearning.repository.CourseRepository;
import com.onlinelearning.repository.EnrolmentRepository;
import com.onlinelearning.repository.LearnerRepository;
import com.onlinelearning.repository.PaymentRepository;
import com.onlinelearning.security.SecurityUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class CertificateService {

    private final CertificateRepository certificates;
    private final LearnerRepository learners;
    private final CourseRepository courses;
    private final EnrolmentRepository enrolments;
    private final PaymentRepository payments;

    public CertificateService(CertificateRepository certificates,
                              LearnerRepository learners,
                              CourseRepository courses,
                              EnrolmentRepository enrolments,
                              PaymentRepository payments) {
        this.certificates = certificates;
        this.learners = learners;
        this.courses = courses;
        this.enrolments = enrolments;
        this.payments = payments;
    }

    @Transactional(readOnly = true)
    public List<CertificateDto> forLearner(Long learnerId) {
        SecurityUtils.requireAdminOrSelfLearner(learnerId);
        Learner learner = learners.findById(learnerId)
                .orElseThrow(() -> new ResourceNotFoundException("Learner not found: " + learnerId));
        List<Certificate> list = certificates.findByLearnerIdOrderByIssuedAtDesc(learnerId);
        Map<Long, Course> courseMap = courses.findAllById(
                list.stream().map(Certificate::getCourseId).collect(Collectors.toSet()))
                .stream().collect(Collectors.toMap(Course::getId, Function.identity()));
        Map<Long, Enrolment> enrolmentByCourse = enrolments.findByLearnerId(learnerId).stream()
                .collect(Collectors.toMap(Enrolment::getCourseId, Function.identity(), (a, b) -> a));

        return list.stream()
                .map(c -> toDto(c, learner, courseMap.get(c.getCourseId()), enrolmentByCourse.get(c.getCourseId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public CertificateDto verify(String certificateNumber) {
        Certificate cert = certificates.findByCertificateNumber(certificateNumber.trim())
                .orElseThrow(() -> new ResourceNotFoundException("Certificate not found: " + certificateNumber));
        Learner learner = learners.findById(cert.getLearnerId()).orElse(null);
        Course course = courses.findById(cert.getCourseId()).orElse(null);
        Enrolment enrolment = enrolments.findByLearnerIdAndCourseId(cert.getLearnerId(), cert.getCourseId()).orElse(null);
        return toDto(cert, learner, course, enrolment);
    }

    private CertificateDto toDto(Certificate cert, Learner l, Course c, Enrolment enrolment) {
        String learnerName = l == null ? "Learner #" + cert.getLearnerId() : l.getFirstName() + " " + l.getLastName();
        String courseTitle = c == null ? "Course #" + cert.getCourseId() : c.getTitle();

        String enrolmentStatus = enrolment == null ? "UNKNOWN" : enrolment.getStatus();
        String paymentStatus = enrolment == null ? "UNKNOWN" : enrolment.getPaymentStatus();
        BigDecimal refundAmount = BigDecimal.ZERO;

        if (enrolment != null) {
            List<Payment> enrolmentPayments = payments.findByEnrolmentId(enrolment.getId());
            refundAmount = enrolmentPayments.stream()
                    .map(p -> p.getRefundAmount() == null ? BigDecimal.ZERO : p.getRefundAmount())
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
        }

        String certificateStatus;
        String policyNote;
        if ("CANCELLED".equalsIgnoreCase(enrolmentStatus)) {
            certificateStatus = "REVOKED";
            policyNote = "Enrolment was cancelled; this certificate is no longer active.";
        } else if ("REFUNDED".equalsIgnoreCase(paymentStatus) || refundAmount.compareTo(BigDecimal.ZERO) > 0) {
            certificateStatus = "VALID_PARTIAL_REFUND";
            policyNote = "Valid certificate: course was 100% completed. A partial refund was issued while net tuition remains paid.";
        } else {
            certificateStatus = "VALID";
            policyNote = "Verified active certificate issued upon 100% course completion.";
        }

        return new CertificateDto(
                cert.getId(), cert.getLearnerId(), learnerName,
                cert.getCourseId(), courseTitle,
                cert.getCertificateNumber(), cert.getCompletionPercentage(), cert.getIssuedAt(),
                certificateStatus, enrolmentStatus, paymentStatus, refundAmount, policyNote
        );
    }
}
