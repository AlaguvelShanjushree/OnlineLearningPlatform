
package com.onlinelearning;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.onlinelearning.dto.CatalogDtos.CouponRequest;
import com.onlinelearning.dto.CatalogDtos.CourseRequest;
import com.onlinelearning.dto.CatalogDtos.LessonRequest;
import com.onlinelearning.dto.EnrolmentDtos.EnrolmentRequest;
import com.onlinelearning.dto.EnrolmentDtos.RefundRequest;
import com.onlinelearning.dto.LearningDtos.ProgressUpdateRequest;
import com.onlinelearning.dto.LearningDtos.QuizAttemptSubmitRequest;
import com.onlinelearning.entity.Payment;
import com.onlinelearning.entity.QuizQuestion;
import com.onlinelearning.exception.BusinessRuleException;
import com.onlinelearning.repository.CertificateRepository;
import com.onlinelearning.repository.EnrolmentRepository;
import com.onlinelearning.repository.PaymentRepository;
import com.onlinelearning.repository.QuizQuestionRepository;
import com.onlinelearning.security.AuthenticatedUser;
import com.onlinelearning.service.CertificateService;
import com.onlinelearning.service.CouponService;
import com.onlinelearning.service.CourseService;
import com.onlinelearning.service.EnrolmentService;
import com.onlinelearning.service.LessonService;
import com.onlinelearning.service.PaymentService;
import com.onlinelearning.service.ProgressService;
import com.onlinelearning.service.QuizService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class WorkflowIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private EnrolmentService enrolmentService;

    @Autowired
    private ProgressService progressService;

    @Autowired
    private QuizService quizService;

    @Autowired
    private CouponService couponService;

    @Autowired
    private EnrolmentRepository enrolmentRepository;

    @Autowired
    private CertificateRepository certificateRepository;

    @Autowired
    private QuizQuestionRepository quizQuestionRepository;

    @Autowired
    private CourseService courseService;

    @Autowired
    private LessonService lessonService;

    @Autowired
    private PaymentService paymentService;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private CertificateService certificateService;

    @AfterEach
    void clearSecurity() {
        SecurityContextHolder.clearContext();
    }

    private void authenticateAs(
            String role,
            Long userId,
            String email,
            Long learnerId,
            Long instructorId
    ) {
        var principal = new AuthenticatedUser(
                userId, email, role, learnerId, instructorId
        );

        var auth = new UsernamePasswordAuthenticationToken(
                principal,
                null,
                List.of(new SimpleGrantedAuthority("ROLE_" + role))
        );

        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    private static org.springframework.test.web.servlet.request.RequestPostProcessor principalToken(
            String role,
            Long userId,
            String email,
            Long learnerId,
            Long instructorId
    ) {
        var principal = new AuthenticatedUser(
                userId, email, role, learnerId, instructorId
        );

        var auth = new UsernamePasswordAuthenticationToken(
                principal,
                null,
                List.of(new SimpleGrantedAuthority("ROLE_" + role))
        );

        return SecurityMockMvcRequestPostProcessors.authentication(auth);
    }

    /**
     * Tests coupon-based enrolment, payment creation and Oracle coupon trigger.
     * The temporary coupon and enrolment are rolled back after the test.
     */
    @Test
    @Transactional
    void learnerEnrolmentWithCouponTriggerAndPaymentRollsBackCleanly() {

        authenticateAs(
                "LEARNER",
                10L,
                "anand@example.com",
                1L,
                null
        );

        // Generate a unique coupon for this test.
        String testCode = "IT_" +
                UUID.randomUUID()
                        .toString()
                        .replace("-", "")
                        .substring(0, 12)
                        .toUpperCase();

        couponService.create(new CouponRequest(
                testCode,
                new BigDecimal("15"),
                LocalDate.now().minusDays(1),
                LocalDate.now().plusDays(30),
                10,
                "N",
                "ACTIVE"
        ));

        // Course 2 costs ₹2,000.
        // 15% discount = ₹300.
        // Final amount = ₹1,700.
        var result = enrolmentService.enrol(
                new EnrolmentRequest(
                        1L,
                        2L,
                        testCode,
                        "UPI"
                )
        );

        assertEquals(
                0,
                new BigDecimal("2000").compareTo(result.originalAmount())
        );

        assertEquals(
                0,
                new BigDecimal("300").compareTo(result.discountAmount())
        );

        assertEquals(
                0,
                new BigDecimal("1700").compareTo(result.finalAmount())
        );

        assertEquals("PAID", result.paymentStatus());

        assertTrue(
                enrolmentRepository.existsByLearnerIdAndCourseId(1L, 2L)
        );
    }

    /**
     * Tests that Oracle rejects a coupon whose usage limit is exhausted.
     */
    @Test
    @Transactional
    void oracleCouponTriggerRejectsExhaustedCouponWithHttp400() throws Exception {

        String body = objectMapper.writeValueAsString(
                new EnrolmentRequest(
                        1L,
                        2L,
                        "WELCOME20",
                        "CARD"
                )
        );

        mockMvc.perform(
                        post("/api/enrolments")
                                .with(principalToken(
                                        "LEARNER",
                                        10L,
                                        "anand@example.com",
                                        1L,
                                        null
                                ))
                                .contentType("application/json")
                                .content(body)
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(
                        "Coupon usage limit has been exceeded."
                ));
    }

    /**
     * Tests lesson completion and automatic certificate generation.
     */
    @Test
    @Transactional
    void lessonCompletionFiresOracleTriggerAndIssuesCertificate() {

        authenticateAs(
                "LEARNER",
                20L,
                "meena@example.com",
                2L,
                null
        );

        // Enrol Learner 2 in Course 1.
        enrolmentService.enrol(
                new EnrolmentRequest(
                        2L,
                        1L,
                        null,
                        "NET_BANKING"
                )
        );

        assertTrue(
                certificateRepository
                        .findByLearnerIdAndCourseId(2L, 1L)
                        .isEmpty()
        );

        // Complete all three lessons.
        progressService.updateProgress(
                new ProgressUpdateRequest(2L, 1L, 1L, 100)
        );

        progressService.updateProgress(
                new ProgressUpdateRequest(2L, 1L, 2L, 100)
        );

        progressService.updateProgress(
                new ProgressUpdateRequest(2L, 1L, 3L, 100)
        );

        var completion = progressService.courseCompletion(2L, 1L);

        assertEquals(
                0,
                new BigDecimal("100").compareTo(
                        completion.completionPercentage()
                )
        );

        assertTrue(
                completion.certificateIssued(),
                "Oracle TRG_ISSUE_CERTIFICATE should issue the certificate automatically"
        );

        assertNotNull(completion.certificateNumber());
    }

    /**
     * Tests quiz submission using actual answers.
     * Marks are calculated by the service, not supplied by the learner.
     */
    @Test
    @Transactional
    void quizSubmissionComputesPassStatusAgainstOracleData() {

        authenticateAs(
                "LEARNER",
                10L,
                "anand@example.com",
                1L,
                null
        );

        // Read quiz questions and their correct options from Oracle.
        Map<Long, String> answers =
                quizQuestionRepository
                        .findByQuizIdOrderByIdAsc(1L)
                        .stream()
                        .collect(Collectors.toMap(
                                QuizQuestion::getId,
                                QuizQuestion::getCorrectOption
                        ));

        assertEquals(
                5,
                answers.size(),
                "Quiz 1 should contain five questions"
        );

        // Submit answers, not manually entered marks.
        var attempt = quizService.submitAttempt(
                1L,
                new QuizAttemptSubmitRequest(
                        1L,
                        null,
                        answers
                )
        );

        assertTrue(attempt.passed());

        assertEquals(
                0,
                new BigDecimal("100").compareTo(
                        attempt.marksObtained()
                ),
                "Submitting all correct answers should produce 100 marks"
        );
    }

    /**
     * Tests role-based access, ownership and report endpoints.
     */
    @Test
    void roleBasedOwnershipAndDashboardsWorkAcrossAllThreeRoles() throws Exception {

        // 1. Public certificate verification.
        mockMvc.perform(
                        get("/api/certificates/verify/CERT-1-1-20261030131556269")
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.learnerName").value("Anand Kumar"));

        // 2. Learner 1 can view their own dashboard.
        mockMvc.perform(
                        get("/api/dashboard/learner/1")
                                .with(principalToken(
                                        "LEARNER",
                                        10L,
                                        "anand@example.com",
                                        1L,
                                        null
                                ))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalEnrolledCourses").value(1))
                .andExpect(jsonPath("$.availableCertificates").value(1));

        // Learner 1 cannot view Learner 2's dashboard.
        mockMvc.perform(
                        get("/api/dashboard/learner/2")
                                .with(principalToken(
                                        "LEARNER",
                                        10L,
                                        "anand@example.com",
                                        1L,
                                        null
                                ))
                )
                .andExpect(status().isForbidden());

        // 3. Instructor 1 can view their own dashboard and payouts.
        mockMvc.perform(
                        get("/api/dashboard/instructor/1")
                                .with(principalToken(
                                        "INSTRUCTOR",
                                        30L,
                                        "arun@example.com",
                                        null,
                                        1L
                                ))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalCourses").value(2));

        mockMvc.perform(
                        get("/api/payouts/instructor/1")
                                .with(principalToken(
                                        "INSTRUCTOR",
                                        30L,
                                        "arun@example.com",
                                        null,
                                        1L
                                ))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());

        // Instructor 1 cannot view Instructor 2's dashboard.
        mockMvc.perform(
                        get("/api/dashboard/instructor/2")
                                .with(principalToken(
                                        "INSTRUCTOR",
                                        30L,
                                        "arun@example.com",
                                        null,
                                        1L
                                ))
                )
                .andExpect(status().isForbidden());

        // Instructor 1 cannot edit Course 2 owned by Instructor 2.
        mockMvc.perform(
                        put("/api/courses/2")
                                .with(principalToken(
                                        "INSTRUCTOR",
                                        30L,
                                        "arun@example.com",
                                        null,
                                        1L
                                ))
                                .contentType("application/json")
                                .content(
                                        "{\"instructorId\":2,\"categoryId\":2,\"title\":\"Hack\",\"price\":100,\"status\":\"ACTIVE\"}"
                                )
                )
                .andExpect(status().isForbidden());

        // 4. Admin can view payout preview.
        mockMvc.perform(
                        get("/api/payouts/preview?month=2026-10-01")
                                .with(principalToken(
                                        "ADMIN",
                                        1L,
                                        "admin@example.com",
                                        null,
                                        null
                                ))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());

        // Admin can access all seven reports.
        for (String report : List.of(
                "monthly-enrolments",
                "course-revenue",
                "instructor-earnings",
                "monthly-payouts",
                "pending-payouts",
                "learner-progress",
                "popular-courses"
        )) {

            mockMvc.perform(
                            get("/api/reports/" + report)
                                    .with(principalToken(
                                            "ADMIN",
                                            1L,
                                            "admin@example.com",
                                            null,
                                            null
                                    ))
                    )
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$").isArray());
        }
    }

    @Test
    @Transactional
    void issue3EmptyCourseCannotBeActivatedOrEnrolledUntilLessonIsAdded() throws Exception {
        // Creating an ACTIVE course directly must fail with HTTP 400.
        mockMvc.perform(
                        post("/api/courses")
                                .with(principalToken("INSTRUCTOR", 30L, "arun@example.com", null, 1L))
                                .contentType("application/json")
                                .content("{\"instructorId\":1,\"categoryId\":1,\"title\":\"Empty Net\",\"price\":1000,\"status\":\"ACTIVE\"}")
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Add at least one lesson before publishing this course."));

        // Save as DRAFT, fail activating with 0 lessons, add a lesson, then activate.
        authenticateAs("INSTRUCTOR", 30L, "arun@example.com", null, 1L);
        var draft = courseService.create(new CourseRequest(1L, 1L, "Empty Net", "Desc", new BigDecimal("1000.00"), "DRAFT"));
        assertEquals("DRAFT", draft.status());

        assertThrows(BusinessRuleException.class, () -> courseService.update(
                draft.id(),
                new CourseRequest(1L, 1L, "Empty Net", "Desc", new BigDecimal("1000.00"), "ACTIVE")
        ));

        lessonService.create(new LessonRequest(draft.id(), "Lesson 1", "Intro", 1, 15));
        var active = courseService.update(
                draft.id(),
                new CourseRequest(1L, 1L, "Empty Net", "Desc", new BigDecimal("1000.00"), "ACTIVE")
        );
        assertEquals("ACTIVE", active.status());

        // Existing Course 21 (Computer Networking) has 0 lessons and must reject enrolment.
        authenticateAs("LEARNER", 20L, "meena@example.com", 2L, null);
        assertThrows(BusinessRuleException.class, () -> enrolmentService.enrol(
                new EnrolmentRequest(2L, 21L, null, "UPI")
        ));
    }

    @Test
    @Transactional
    void issue4RefundAndCertificatePolicyWorksConsistentlyAcrossIncompleteAndCompletedCourses() {
        // 1. Existing partial-refunded completed certificate verifies consistently.
        var existingCert = certificateService.verify("CERT-21-1-20261205094935597");
        assertEquals("VALID_PARTIAL_REFUND", existingCert.certificateStatus());
        assertEquals("COMPLETED", existingCert.enrolmentStatus());
        assertEquals("REFUNDED", existingCert.paymentStatus());

        // 2. Incomplete course full refund cancels enrolment and blocks progress/quiz.
        authenticateAs("LEARNER", 20L, "meena@example.com", 2L, null);
        var incompleteEnrol = enrolmentService.enrol(new EnrolmentRequest(2L, 1L, null, "UPI"));
        Payment incompletePayment = paymentRepository.findByEnrolmentId(incompleteEnrol.id()).get(0);

        authenticateAs("ADMIN", 1L, "admin@example.com", null, null);
        var refunded = paymentService.refund(incompletePayment.getId(), new RefundRequest(incompletePayment.getAmount()));
        assertEquals("CANCELLED", refunded.enrolmentStatus());

        authenticateAs("LEARNER", 20L, "meena@example.com", 2L, null);
        assertThrows(BusinessRuleException.class,
                () -> progressService.updateProgress(new ProgressUpdateRequest(2L, 1L, 1L, 100)));

        // 3. Completed course with issued certificate blocks full refund.
        var completedEnrol = enrolmentService.enrol(new EnrolmentRequest(2L, 5L, null, "CARD"));
        var course5Lessons = lessonService.listForCourse(5L);
        assertFalse(course5Lessons.isEmpty());
        for (var lesson : course5Lessons) {
            progressService.updateProgress(new ProgressUpdateRequest(2L, 5L, lesson.id(), 100));
        }
        Payment completedPayment = paymentRepository.findByEnrolmentId(completedEnrol.id()).get(0);

        authenticateAs("ADMIN", 1L, "admin@example.com", null, null);
        assertThrows(BusinessRuleException.class,
                () -> paymentService.refund(completedPayment.getId(), new RefundRequest(completedPayment.getAmount())));
    }
}
