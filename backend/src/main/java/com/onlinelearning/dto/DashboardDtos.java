package com.onlinelearning.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public final class DashboardDtos {
    private DashboardDtos() {}

    public record AdminDashboardDto(
            long totalLearners,
            long totalInstructors,
            long totalCourses,
            long totalEnrolments,
            BigDecimal totalRevenue,
            BigDecimal totalInstructorEarnings,
            long pendingPayoutCount,
            BigDecimal pendingPayoutAmount,
            long paidPayoutCount,
            BigDecimal paidPayoutAmount,
            List<Map<String, Object>> recentEnrolments,
            List<Map<String, Object>> monthlyRevenueChart,
            List<Map<String, Object>> popularCoursesChart
    ) {}

    public record InstructorDashboardDto(
            Long instructorId,
            long totalCourses,
            long totalEnrolledLearners,
            BigDecimal totalEarnings,
            BigDecimal pendingPayoutAmount,
            BigDecimal paidPayoutAmount,
            long pendingPayoutCount,
            long paidPayoutCount,
            List<Map<String, Object>> coursePerformance
    ) {}

    public record LearnerDashboardDto(
            Long learnerId,
            long totalEnrolledCourses,
            long completedCourses,
            long inProgressCourses,
            BigDecimal overallLearningProgress,
            long availableCertificates,
            List<Map<String, Object>> courseCompletions,
            List<Map<String, Object>> recentActivities
    ) {}
}
