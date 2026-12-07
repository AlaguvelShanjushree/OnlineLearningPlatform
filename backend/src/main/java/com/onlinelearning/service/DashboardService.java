package com.onlinelearning.service;

import com.onlinelearning.dto.DashboardDtos.*;
import com.onlinelearning.exception.ResourceNotFoundException;
import com.onlinelearning.repository.*;
import com.onlinelearning.security.SecurityUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;

@Service
public class DashboardService {

    private final OracleAnalyticsRepository analytics;
    private final InstructorRepository instructors;
    private final LearnerRepository learners;
    private final CertificateRepository certificates;

    public DashboardService(OracleAnalyticsRepository analytics,
                            InstructorRepository instructors,
                            LearnerRepository learners,
                            CertificateRepository certificates) {
        this.analytics = analytics;
        this.instructors = instructors;
        this.learners = learners;
        this.certificates = certificates;
    }

    @Transactional(readOnly = true)
    public AdminDashboardDto adminDashboard() {
        Map<String, Object> summary = analytics.getAdminDashboardSummary();
        return new AdminDashboardDto(
                asLong(summary.get("TOTAL_LEARNERS")),
                asLong(summary.get("TOTAL_INSTRUCTORS")),
                asLong(summary.get("TOTAL_COURSES")),
                asLong(summary.get("TOTAL_ENROLMENTS")),
                asDecimal(summary.get("TOTAL_REVENUE")),
                asDecimal(summary.get("TOTAL_INSTRUCTOR_EARNINGS")),
                asLong(summary.get("PENDING_PAYOUT_COUNT")),
                asDecimal(summary.get("PENDING_PAYOUT_AMOUNT")),
                asLong(summary.get("PAID_PAYOUT_COUNT")),
                asDecimal(summary.get("PAID_PAYOUT_AMOUNT")),
                analytics.findRecentEnrolmentsView(10),
                analytics.getMonthlyRevenueChart(),
                analytics.getPopularCoursesChart(6)
        );
    }

    @Transactional(readOnly = true)
    public InstructorDashboardDto instructorDashboard(Long instructorId) {
        SecurityUtils.requireAdminOrSelfInstructor(instructorId);
        if (!instructors.existsById(instructorId)) {
            throw new ResourceNotFoundException("Instructor not found: " + instructorId);
        }
        Map<String, Object> summary = analytics.getInstructorDashboardSummary(instructorId);
        List<Map<String, Object>> performance = analytics.getInstructorCoursePerformance(instructorId);
        return new InstructorDashboardDto(
                instructorId,
                asLong(summary.get("TOTAL_COURSES")),
                asLong(summary.get("TOTAL_LEARNERS")),
                asDecimal(summary.get("TOTAL_EARNINGS")),
                asDecimal(summary.get("PENDING_PAYOUT_AMOUNT")),
                asDecimal(summary.get("PAID_PAYOUT_AMOUNT")),
                asLong(summary.get("PENDING_PAYOUT_COUNT")),
                asLong(summary.get("PAID_PAYOUT_COUNT")),
                performance
        );
    }

    @Transactional(readOnly = true)
    public LearnerDashboardDto learnerDashboard(Long learnerId) {
        SecurityUtils.requireAdminOrSelfLearner(learnerId);
        if (!learners.existsById(learnerId)) {
            throw new ResourceNotFoundException("Learner not found: " + learnerId);
        }
        List<Map<String, Object>> completions = analytics.findLearnerCompletionsView(learnerId);
        long totalEnrolled = completions.size();
        long completed = completions.stream()
                .filter(row -> asDecimal(row.get("COMPLETION_PERCENTAGE")).compareTo(BigDecimal.valueOf(100)) >= 0)
                .count();
        long inProgress = totalEnrolled - completed;
        BigDecimal overall = BigDecimal.ZERO;
        if (!completions.isEmpty()) {
            BigDecimal sum = completions.stream()
                    .map(row -> asDecimal(row.get("COMPLETION_PERCENTAGE")))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            overall = sum.divide(BigDecimal.valueOf(completions.size()), 2, RoundingMode.HALF_UP);
        }
        long certCount = certificates.findByLearnerId(learnerId).size();
        List<Map<String, Object>> recent = analytics.getLearnerRecentActivities(learnerId, 10);

        return new LearnerDashboardDto(
                learnerId, totalEnrolled, completed, inProgress,
                overall, certCount, completions, recent
        );
    }

    private long asLong(Object val) {
        return val instanceof Number n ? n.longValue() : 0L;
    }

    private BigDecimal asDecimal(Object val) {
        if (val instanceof BigDecimal bd) return bd;
        if (val instanceof Number n) return BigDecimal.valueOf(n.doubleValue());
        return BigDecimal.ZERO;
    }
}
