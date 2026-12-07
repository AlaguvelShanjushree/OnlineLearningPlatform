package com.onlinelearning.controller;

import com.onlinelearning.dto.DashboardDtos.*;
import com.onlinelearning.service.DashboardService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/admin")
    @PreAuthorize("hasRole('ADMIN')")
    public AdminDashboardDto admin() {
        return dashboardService.adminDashboard();
    }

    @GetMapping("/instructor/{instructorId}")
    @PreAuthorize("hasAnyRole('ADMIN','INSTRUCTOR')")
    public InstructorDashboardDto instructor(@PathVariable Long instructorId) {
        return dashboardService.instructorDashboard(instructorId);
    }

    @GetMapping("/learner/{learnerId}")
    @PreAuthorize("hasAnyRole('ADMIN','LEARNER')")
    public LearnerDashboardDto learner(@PathVariable Long learnerId) {
        return dashboardService.learnerDashboard(learnerId);
    }
}
