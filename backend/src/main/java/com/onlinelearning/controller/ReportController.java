package com.onlinelearning.controller;

import com.onlinelearning.service.ReportService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/reports")
@PreAuthorize("hasRole('ADMIN')")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/monthly-enrolments")
    public List<Map<String, Object>> monthlyEnrolments() {
        return reportService.monthlyEnrolments();
    }

    @GetMapping("/course-revenue")
    public List<Map<String, Object>> courseRevenue() {
        return reportService.courseRevenue();
    }

    @GetMapping("/instructor-earnings")
    public List<Map<String, Object>> instructorEarnings() {
        return reportService.instructorEarnings();
    }

    @GetMapping("/monthly-payouts")
    public List<Map<String, Object>> monthlyPayouts() {
        return reportService.monthlyPayouts();
    }

    @GetMapping("/pending-payouts")
    public List<Map<String, Object>> pendingPayouts() {
        return reportService.pendingPayouts();
    }

    @GetMapping("/learner-progress")
    public List<Map<String, Object>> learnerProgress() {
        return reportService.learnerProgress();
    }

    @GetMapping("/popular-courses")
    public List<Map<String, Object>> popularCourses() {
        return reportService.popularCourses();
    }
}
