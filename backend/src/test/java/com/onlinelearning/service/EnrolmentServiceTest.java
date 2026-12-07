package com.onlinelearning.service;

import com.onlinelearning.dto.EnrolmentDtos.EnrolmentDto;
import com.onlinelearning.dto.EnrolmentDtos.EnrolmentRequest;
import com.onlinelearning.entity.*;
import com.onlinelearning.exception.BusinessRuleException;
import com.onlinelearning.exception.DuplicateResourceException;
import com.onlinelearning.repository.*;
import com.onlinelearning.security.AuthenticatedUser;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EnrolmentServiceTest {

    @Mock private EnrolmentRepository enrolmentRepository;
    @Mock private LearnerRepository learnerRepository;
    @Mock private CourseRepository courseRepository;
    @Mock private CouponRepository couponRepository;
    @Mock private PaymentRepository paymentRepository;
    @Mock private LessonRepository lessonRepository;
    @Mock private OracleAnalyticsRepository analyticsRepository;
    @Mock private CourseService courseService;

    private EnrolmentService enrolmentService;

    @BeforeEach
    void setUp() {
        enrolmentService = new EnrolmentService(
                enrolmentRepository, learnerRepository, courseRepository,
                couponRepository, paymentRepository, lessonRepository,
                analyticsRepository, courseService
        );
        var user = new AuthenticatedUser(1L, "anand@example.com", "LEARNER", 1L, null);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user, null, List.of())
        );
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void enrolRejectsDuplicateEnrolment() {
        Learner learner = new Learner();
        learner.setId(1L);
        learner.setStatus("ACTIVE");
        when(learnerRepository.findById(1L)).thenReturn(Optional.of(learner));
        when(enrolmentRepository.existsByLearnerIdAndCourseId(1L, 2L)).thenReturn(true);

        var req = new EnrolmentRequest(1L, 2L, null, "UPI");
        assertThrows(DuplicateResourceException.class, () -> enrolmentService.enrol(req));
    }

    @Test
    void enrolRejectsInactiveCourse() {
        Learner learner = new Learner();
        learner.setId(1L);
        learner.setStatus("ACTIVE");
        when(learnerRepository.findById(1L)).thenReturn(Optional.of(learner));
        when(enrolmentRepository.existsByLearnerIdAndCourseId(1L, 2L)).thenReturn(false);

        Course inactive = new Course();
        inactive.setId(2L);
        inactive.setStatus("DRAFT");
        when(courseRepository.findById(2L)).thenReturn(Optional.of(inactive));

        var req = new EnrolmentRequest(1L, 2L, null, "CARD");
        assertThrows(BusinessRuleException.class, () -> enrolmentService.enrol(req));
    }

    @Test
    void enrolComputesDiscountAndCreatesPayment() {
        Learner learner = new Learner();
        learner.setId(1L);
        learner.setFirstName("Anand");
        learner.setLastName("Kumar");
        learner.setStatus("ACTIVE");
        when(learnerRepository.findById(1L)).thenReturn(Optional.of(learner));
        when(enrolmentRepository.existsByLearnerIdAndCourseId(1L, 3L)).thenReturn(false);

        Course course = new Course();
        course.setId(3L);
        course.setTitle("Cloud Basics");
        course.setPrice(new BigDecimal("2000.00"));
        course.setStatus("ACTIVE");
        when(courseRepository.findById(3L)).thenReturn(Optional.of(course));
        when(lessonRepository.countByCourseId(3L)).thenReturn(3L);

        Coupon coupon = new Coupon();
        coupon.setId(2L);
        coupon.setCode("LEARN10");
        coupon.setDiscountPct(new BigDecimal("10.00"));
        when(couponRepository.findByCodeIgnoreCase("LEARN10")).thenReturn(Optional.of(coupon));

        when(enrolmentRepository.saveAndFlush(any(Enrolment.class))).thenAnswer(inv -> {
            Enrolment e = inv.getArgument(0);
            e.setId(99L);
            return e;
        });

        EnrolmentDto result = enrolmentService.enrol(new EnrolmentRequest(1L, 3L, "LEARN10", "UPI"));
        assertEquals(new BigDecimal("2000.00"), result.originalAmount());
        assertEquals(new BigDecimal("200.00"), result.discountAmount());
        assertEquals(new BigDecimal("1800.00"), result.finalAmount());
        assertEquals("PAID", result.paymentStatus());
        verify(paymentRepository).save(any(Payment.class));
    }

    @Test
    void enrolRejectsActiveCourseWithZeroLessons() {
        Learner learner = new Learner();
        learner.setId(1L);
        learner.setStatus("ACTIVE");
        when(learnerRepository.findById(1L)).thenReturn(Optional.of(learner));
        when(enrolmentRepository.existsByLearnerIdAndCourseId(1L, 21L)).thenReturn(false);

        Course emptyCourse = new Course();
        emptyCourse.setId(21L);
        emptyCourse.setTitle("Computer Networking");
        emptyCourse.setStatus("ACTIVE");
        when(courseRepository.findById(21L)).thenReturn(Optional.of(emptyCourse));
        when(lessonRepository.countByCourseId(21L)).thenReturn(0L);

        var req = new EnrolmentRequest(1L, 21L, null, "UPI");
        assertThrows(BusinessRuleException.class, () -> enrolmentService.enrol(req));
        verify(enrolmentRepository, never()).saveAndFlush(any());
    }
}
