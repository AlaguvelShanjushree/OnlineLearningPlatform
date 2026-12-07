package com.onlinelearning.service;

import com.onlinelearning.dto.EnrolmentDtos.PaymentDto;
import com.onlinelearning.dto.EnrolmentDtos.RefundRequest;
import com.onlinelearning.entity.Certificate;
import com.onlinelearning.entity.Course;
import com.onlinelearning.entity.Enrolment;
import com.onlinelearning.entity.Learner;
import com.onlinelearning.entity.Payment;
import com.onlinelearning.exception.BusinessRuleException;
import com.onlinelearning.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock private PaymentRepository paymentRepository;
    @Mock private EnrolmentRepository enrolmentRepository;
    @Mock private LearnerRepository learnerRepository;
    @Mock private CourseRepository courseRepository;
    @Mock private CertificateRepository certificateRepository;
    @Mock private OracleAnalyticsRepository analyticsRepository;

    private PaymentService paymentService;

    @BeforeEach
    void setUp() {
        paymentService = new PaymentService(
                paymentRepository, enrolmentRepository, learnerRepository,
                courseRepository, certificateRepository, analyticsRepository
        );
    }

    @Test
    void fullRefundOnIncompleteCourseCancelsEnrolment() {
        Payment payment = new Payment();
        payment.setId(10L);
        payment.setEnrolmentId(100L);
        payment.setAmount(new BigDecimal("2000.00"));
        payment.setStatus("SUCCESS");
        when(paymentRepository.findById(10L)).thenReturn(Optional.of(payment));

        Enrolment enrolment = new Enrolment();
        enrolment.setId(100L);
        enrolment.setLearnerId(1L);
        enrolment.setCourseId(2L);
        enrolment.setStatus("ACTIVE");
        enrolment.setPaymentStatus("PAID");
        when(enrolmentRepository.findById(100L)).thenReturn(Optional.of(enrolment));
        when(certificateRepository.findByLearnerIdAndCourseId(1L, 2L)).thenReturn(Optional.empty());
        when(analyticsRepository.getCourseCompletionPercentage(1L, 2L)).thenReturn(new BigDecimal("33.33"));
        when(paymentRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(enrolmentRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(learnerRepository.findById(1L)).thenReturn(Optional.of(new Learner()));
        when(courseRepository.findById(2L)).thenReturn(Optional.of(new Course()));

        PaymentDto dto = paymentService.refund(10L, new RefundRequest(new BigDecimal("2000.00")));
        assertEquals("REFUNDED", dto.status());
        assertEquals("CANCELLED", dto.enrolmentStatus());
        assertEquals("CANCELLED", enrolment.getStatus());
        assertEquals("REFUNDED", enrolment.getPaymentStatus());
    }

    @Test
    void partialRefundOnIncompleteCourseKeepsEnrolmentActive() {
        Payment payment = new Payment();
        payment.setId(11L);
        payment.setEnrolmentId(101L);
        payment.setAmount(new BigDecimal("2000.00"));
        payment.setStatus("SUCCESS");
        when(paymentRepository.findById(11L)).thenReturn(Optional.of(payment));

        Enrolment enrolment = new Enrolment();
        enrolment.setId(101L);
        enrolment.setLearnerId(1L);
        enrolment.setCourseId(2L);
        enrolment.setStatus("ACTIVE");
        enrolment.setPaymentStatus("PAID");
        when(enrolmentRepository.findById(101L)).thenReturn(Optional.of(enrolment));
        when(certificateRepository.findByLearnerIdAndCourseId(1L, 2L)).thenReturn(Optional.empty());
        when(analyticsRepository.getCourseCompletionPercentage(1L, 2L)).thenReturn(new BigDecimal("33.33"));
        when(paymentRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(enrolmentRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(learnerRepository.findById(1L)).thenReturn(Optional.of(new Learner()));
        when(courseRepository.findById(2L)).thenReturn(Optional.of(new Course()));

        PaymentDto dto = paymentService.refund(11L, new RefundRequest(new BigDecimal("500.00")));
        assertEquals("REFUNDED", dto.status());
        assertEquals("ACTIVE", dto.enrolmentStatus());
        assertEquals("ACTIVE", enrolment.getStatus());
    }

    @Test
    void fullRefundOnCompletedOrCertifiedCourseIsBlocked() {
        Payment payment = new Payment();
        payment.setId(12L);
        payment.setEnrolmentId(102L);
        payment.setAmount(new BigDecimal("1800.00"));
        payment.setStatus("SUCCESS");
        when(paymentRepository.findById(12L)).thenReturn(Optional.of(payment));

        Enrolment enrolment = new Enrolment();
        enrolment.setId(102L);
        enrolment.setLearnerId(21L);
        enrolment.setCourseId(1L);
        enrolment.setStatus("COMPLETED");
        enrolment.setPaymentStatus("PAID");
        when(enrolmentRepository.findById(102L)).thenReturn(Optional.of(enrolment));
        when(certificateRepository.findByLearnerIdAndCourseId(21L, 1L)).thenReturn(Optional.of(new Certificate()));
        when(analyticsRepository.getCourseCompletionPercentage(21L, 1L)).thenReturn(new BigDecimal("100.00"));

        assertThrows(BusinessRuleException.class,
                () -> paymentService.refund(12L, new RefundRequest(new BigDecimal("1800.00"))));
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void partialRefundOnCompletedCoursePreservesCompletedStatusAndCertificate() {
        Payment payment = new Payment();
        payment.setId(13L);
        payment.setEnrolmentId(103L);
        payment.setAmount(new BigDecimal("1800.00"));
        payment.setStatus("SUCCESS");
        when(paymentRepository.findById(13L)).thenReturn(Optional.of(payment));

        Enrolment enrolment = new Enrolment();
        enrolment.setId(103L);
        enrolment.setLearnerId(21L);
        enrolment.setCourseId(1L);
        enrolment.setStatus("COMPLETED");
        enrolment.setPaymentStatus("PAID");
        when(enrolmentRepository.findById(103L)).thenReturn(Optional.of(enrolment));
        when(certificateRepository.findByLearnerIdAndCourseId(21L, 1L)).thenReturn(Optional.of(new Certificate()));
        when(analyticsRepository.getCourseCompletionPercentage(21L, 1L)).thenReturn(new BigDecimal("100.00"));
        when(paymentRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(enrolmentRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(learnerRepository.findById(21L)).thenReturn(Optional.of(new Learner()));
        when(courseRepository.findById(1L)).thenReturn(Optional.of(new Course()));

        PaymentDto dto = paymentService.refund(13L, new RefundRequest(new BigDecimal("800.00")));
        assertEquals("REFUNDED", dto.status());
        assertEquals("COMPLETED", dto.enrolmentStatus());
        assertTrue(dto.certificateIssued());
    }
}
