package com.onlinelearning.controller;

import com.onlinelearning.dto.CatalogDtos.InstructorDto;
import com.onlinelearning.dto.CatalogDtos.InstructorRequest;
import com.onlinelearning.repository.OracleAnalyticsRepository;
import com.onlinelearning.security.SecurityUtils;
import com.onlinelearning.service.InstructorService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
public class InstructorController {

    private final InstructorService instructorService;
    private final OracleAnalyticsRepository analytics;

    public InstructorController(InstructorService instructorService, OracleAnalyticsRepository analytics) {
        this.instructorService = instructorService;
        this.analytics = analytics;
    }

    @GetMapping("/api/admin/instructors")
    @PreAuthorize("hasRole('ADMIN')")
    public Page<InstructorDto> list(@RequestParam(required = false) String status,
                                    @RequestParam(required = false) String search,
                                    @PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return instructorService.search(status, search, pageable);
    }

    @GetMapping({"/api/admin/instructors/{id}", "/api/instructors/{id}"})
    @PreAuthorize("hasAnyRole('ADMIN','INSTRUCTOR')")
    public InstructorDto get(@PathVariable Long id) {
        return instructorService.get(id);
    }

    @GetMapping("/api/instructors/{id}/learners")
    @PreAuthorize("hasAnyRole('ADMIN','INSTRUCTOR')")
    public List<Map<String, Object>> enrolledLearners(@PathVariable Long id) {
        SecurityUtils.requireAdminOrSelfInstructor(id);
        return analytics.getInstructorEnrolledLearners(id);
    }

    @PostMapping("/api/admin/instructors")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<InstructorDto> create(@Valid @RequestBody InstructorRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(instructorService.create(request));
    }

    @PutMapping("/api/admin/instructors/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public InstructorDto update(@PathVariable Long id, @Valid @RequestBody InstructorRequest request) {
        return instructorService.update(id, request);
    }

    @DeleteMapping("/api/admin/instructors/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deactivate(@PathVariable Long id) {
        instructorService.deactivate(id);
        return ResponseEntity.noContent().build();
    }
}
