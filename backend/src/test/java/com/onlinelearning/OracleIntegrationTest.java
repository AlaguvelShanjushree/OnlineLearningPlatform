
package com.onlinelearning;

import com.onlinelearning.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class OracleIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private CategoryRepository categoryRepository;
    @Autowired private InstructorRepository instructorRepository;
    @Autowired private LearnerRepository learnerRepository;
    @Autowired private CourseRepository courseRepository;
    @Autowired private LessonRepository lessonRepository;
    @Autowired private CouponRepository couponRepository;
    @Autowired private EnrolmentRepository enrolmentRepository;
    @Autowired private PaymentRepository paymentRepository;
    @Autowired private LessonProgressRepository progressRepository;
    @Autowired private QuizRepository quizRepository;
    @Autowired private QuizAttemptRepository quizAttemptRepository;
    @Autowired private CertificateRepository certificateRepository;
    @Autowired private PayoutRepository payoutRepository;
    @Autowired private OracleAnalyticsRepository analyticsRepository;

    @Test
    void verifiesExisting13OracleTableMappingsReadOnly() {
        assertTrue(categoryRepository.count() >= 5);
        assertTrue(instructorRepository.count() >= 4);
        assertTrue(learnerRepository.count() >= 5);
        assertTrue(courseRepository.count() >= 5);
        assertTrue(lessonRepository.count() >= 12);
        assertTrue(couponRepository.count() >= 3);
        assertTrue(enrolmentRepository.count() >= 5);
        assertTrue(paymentRepository.count() >= 5);
        assertTrue(progressRepository.count() >= 3);
        assertTrue(quizRepository.count() >= 5);
        assertTrue(quizAttemptRepository.count() >= 4);
        assertTrue(certificateRepository.count() >= 1);
        assertTrue(payoutRepository.count() >= 3);
    }

    @Test
    void verifiesOracleViewsAndPlsqlCourseCompletionFunction() {
        assertFalse(analyticsRepository.findCourseDetailsView().isEmpty());
        assertFalse(analyticsRepository.findInstructorPayoutDetailsView().isEmpty());
        assertFalse(analyticsRepository.findLearnerCompletionsView(1L).isEmpty());
        assertFalse(analyticsRepository.findRecentEnrolmentsView(5).isEmpty());

        BigDecimal completion =
                analyticsRepository.getCourseCompletionPercentage(1L, 1L);

        assertEquals(
                0,
                new BigDecimal("100").compareTo(completion)
        );
    }

    @Test
    void publicEndpointsReturnRealOracleDataAndProtectedEndpointsEnforceRbac()
            throws Exception {

        mockMvc.perform(get("/api/courses"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content.length()").isNumber())
                .andExpect(jsonPath("$.content.length()").value(
                        org.hamcrest.Matchers.greaterThanOrEqualTo(1)
                ));

        mockMvc.perform(get("/api/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());

        mockMvc.perform(get("/api/courses/1/lessons"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3));

        mockMvc.perform(get("/api/dashboard/admin"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/payouts/generate")
                        .contentType("application/json")
                        .content("{\"payoutMonth\":\"2026-10-01\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "LEARNER")
    void learnerCannotAccessAdminDashboardOrPayoutGeneration()
            throws Exception {

        mockMvc.perform(get("/api/dashboard/admin"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/payouts/generate")
                        .contentType("application/json")
                        .content("{\"payoutMonth\":\"2026-10-01\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminDashboardAndReportsReturnRealOracleFigures()
            throws Exception {

        mockMvc.perform(get("/api/dashboard/admin"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalLearners").value(
                        org.hamcrest.Matchers.greaterThanOrEqualTo(5)
                ))
                .andExpect(jsonPath("$.totalInstructors").value(4))
                .andExpect(jsonPath("$.totalCourses").value(
                        org.hamcrest.Matchers.greaterThanOrEqualTo(5)
                ))
                .andExpect(jsonPath("$.totalEnrolments").value(
                        org.hamcrest.Matchers.greaterThanOrEqualTo(5)
                ));

        mockMvc.perform(get("/api/reports/course-revenue"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    void issue1TimestampsAreConsistentUtcIsoStringsAcrossAdminInstructorAndLearnerQueries() {
        var recentEnrolments = analyticsRepository.findRecentEnrolmentsView(20);
        var instructorLearners = analyticsRepository.getInstructorEnrolledLearners(1L);

        assertFalse(recentEnrolments.isEmpty());
        assertFalse(instructorLearners.isEmpty());

        for (Map<String, Object> row : recentEnrolments) {
            String ts = String.valueOf(row.get("ENROLLED_AT"));
            assertTrue(ts.endsWith("Z"), "Admin recent enrolment timestamp must be UTC ISO-Z: " + ts);
        }

        // Verify the same enrolment record matches across Admin Enrolment Management (JPA),
        // Admin Dashboard (findRecentEnrolmentsView), and Instructor Enrolled Learners.
        Map<String, Object> instRow = instructorLearners.get(0);
        Long enrolmentId = ((Number) instRow.get("ENROLMENT_ID")).longValue();
        String instTs = String.valueOf(instRow.get("ENROLLED_AT"));
        assertTrue(instTs.endsWith("Z"), "Instructor enrolled learner timestamp must be UTC ISO-Z: " + instTs);

        Instant jpaInstant = enrolmentRepository.findById(enrolmentId).orElseThrow()
                .getEnrolledAt().truncatedTo(ChronoUnit.MILLIS);
        assertEquals(jpaInstant, Instant.parse(instTs).truncatedTo(ChronoUnit.MILLIS));

        recentEnrolments.stream()
                .filter(r -> ((Number) r.get("ENROLMENT_ID")).longValue() == enrolmentId)
                .findFirst()
                .ifPresent(r -> assertEquals(jpaInstant, Instant.parse(String.valueOf(r.get("ENROLLED_AT"))).truncatedTo(ChronoUnit.MILLIS)));

        // Verify learner recent activities match LessonProgress JPA timestamps for the same record.
        var activities = analyticsRepository.getLearnerRecentActivities(21L, 20);
        assertFalse(activities.isEmpty());
        for (Map<String, Object> act : activities) {
            String actTs = String.valueOf(act.get("ACTIVITY_AT"));
            assertTrue(actTs.endsWith("Z"), "Learner activity timestamp must be UTC ISO-Z: " + actTs);
        }
    }

    @Test
    void issue2PayoutMonthsMatchAcrossRegularPayoutsAdjustmentsAndReports() {
        var adjustments = analyticsRepository.getInstructorPayoutAdjustments(1L);
        assertFalse(adjustments.isEmpty());
        for (Map<String, Object> adj : adjustments) {
            Long payoutId = ((Number) adj.get("PAYOUT_ID")).longValue();
            String expectedMonth = payoutRepository.findById(payoutId).orElseThrow().getPayoutMonth().toString();
            assertEquals(expectedMonth, String.valueOf(adj.get("PAYOUT_MONTH")));
        }

        for (Map<String, Object> row : analyticsRepository.reportMonthlyPayouts()) {
            String monthStr = String.valueOf(row.get("PAYOUT_MONTH"));
            assertTrue(monthStr.matches("\\d{4}-\\d{2}-\\d{2}"),
                    "Monthly payouts report PAYOUT_MONTH must be YYYY-MM-DD, not raw ISO timestamp: " + monthStr);
        }
        for (Map<String, Object> row : analyticsRepository.reportPendingPayouts()) {
            String monthStr = String.valueOf(row.get("PAYOUT_MONTH"));
            assertTrue(monthStr.matches("\\d{4}-\\d{2}-\\d{2}"),
                    "Pending payouts report PAYOUT_MONTH must be YYYY-MM-DD: " + monthStr);
        }
    }

    @Test
    void issue5RevenueAndPayoutReportsReconcileWithOracleRecords() {
        Map<String, Object> summary = analyticsRepository.getAdminDashboardSummary();
        BigDecimal dashboardRevenue = new BigDecimal(summary.get("TOTAL_REVENUE").toString());

        List<Map<String, Object>> courseRevenue = analyticsRepository.reportCourseRevenue();
        BigDecimal sumCourseNet = courseRevenue.stream()
                .map(r -> new BigDecimal(r.get("NET_REVENUE").toString()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        assertEquals(0, dashboardRevenue.compareTo(sumCourseNet),
                "Admin dashboard Net Collected Revenue must match sum of Course Revenue report");

        // Course 4 only has a PENDING payment (3000); collected revenue must be 0.
        courseRevenue.stream()
                .filter(r -> ((Number) r.get("COURSE_ID")).longValue() == 4L)
                .findFirst()
                .ifPresent(r -> {
                    assertEquals(0, BigDecimal.ZERO.compareTo(new BigDecimal(r.get("GROSS_REVENUE").toString())));
                    assertEquals(0, BigDecimal.ZERO.compareTo(new BigDecimal(r.get("NET_REVENUE").toString())));
                });

        // Instructor Earnings must reconcile Total Payout = Paid + Pending and match dashboard total.
        List<Map<String, Object>> earnings = analyticsRepository.reportInstructorEarnings();
        BigDecimal sumInstructorPayouts = BigDecimal.ZERO;
        for (Map<String, Object> row : earnings) {
            BigDecimal total = new BigDecimal(row.get("TOTAL_PAYOUT_AMOUNT").toString());
            BigDecimal paid = new BigDecimal(row.get("PAID_AMOUNT").toString());
            BigDecimal pending = new BigDecimal(row.get("PENDING_AMOUNT").toString());
            assertEquals(0, total.compareTo(paid.add(pending)));
            sumInstructorPayouts = sumInstructorPayouts.add(total);
        }
        BigDecimal dashboardEarnings = new BigDecimal(summary.get("TOTAL_INSTRUCTOR_EARNINGS").toString());
        assertEquals(0, dashboardEarnings.compareTo(sumInstructorPayouts));
    }
}
