package com.onlinelearning.service;

import com.onlinelearning.repository.OracleAnalyticsRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
public class ReportService {

    private final OracleAnalyticsRepository analytics;

    public ReportService(OracleAnalyticsRepository analytics) {
        this.analytics = analytics;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> monthlyEnrolments() {
        return analytics.reportMonthlyEnrolments();
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> courseRevenue() {
        return analytics.reportCourseRevenue();
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> instructorEarnings() {
        return analytics.reportInstructorEarnings();
    }
    @Transactional(readOnly = true)
    public List<Map<String, Object>> monthlyPayouts() {
        return analytics.reportMonthlyPayouts();
    }
    @Transactional(readOnly = true)
    public List<Map<String, Object>> pendingPayouts() {
        return analytics.reportPendingPayouts();
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> learnerProgress() {
        return analytics.reportLearnerProgress();
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> popularCourses() {
        return analytics.getPopularCoursesChart(20);
    }
}
