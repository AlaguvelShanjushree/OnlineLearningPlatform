package com.onlinelearning.controller;

import com.onlinelearning.dto.EnrolmentDtos.EnrolmentDto;
import com.onlinelearning.dto.EnrolmentDtos.EnrolmentRequest;
import com.onlinelearning.service.EnrolmentService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/enrolments")
public class EnrolmentController {

    private final EnrolmentService enrolmentService;

    public EnrolmentController(EnrolmentService enrolmentService) {
        this.enrolmentService = enrolmentService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','LEARNER')")
    public ResponseEntity<EnrolmentDto> enrol(@Valid @RequestBody EnrolmentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(enrolmentService.enrol(request));
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public Page<EnrolmentDto> list(@RequestParam(required = false) String status,
                                   @RequestParam(required = false) String paymentStatus,
                                   @RequestParam(required = false) Long courseId,
                                   @RequestParam(required = false) Long learnerId,
                                   @PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return enrolmentService.search(status, paymentStatus, courseId, learnerId, pageable);
    }

    @GetMapping("/learner/{learnerId}")
    @PreAuthorize("hasAnyRole('ADMIN','LEARNER')")
    public Page<EnrolmentDto> forLearner(@PathVariable Long learnerId,
                                         @PageableDefault(size = 20, sort = "enrolledAt") Pageable pageable) {
        return enrolmentService.forLearner(learnerId, pageable);
    }

    @GetMapping("/course/{courseId}")
    @PreAuthorize("hasAnyRole('ADMIN','INSTRUCTOR')")
    public List<EnrolmentDto> forCourse(@PathVariable Long courseId) {
        return enrolmentService.forCourse(courseId);
    }
}
