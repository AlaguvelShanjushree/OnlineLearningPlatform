package com.onlinelearning.controller;

import com.onlinelearning.dto.CatalogDtos.CourseDto;
import com.onlinelearning.dto.CatalogDtos.CourseRequest;
import com.onlinelearning.repository.OracleAnalyticsRepository;
import com.onlinelearning.service.CourseService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/courses")
public class CourseController {

    private final CourseService courseService;
    private final OracleAnalyticsRepository analytics;

    public CourseController(CourseService courseService, OracleAnalyticsRepository analytics) {
        this.courseService = courseService;
        this.analytics = analytics;
    }

    @GetMapping
    public Page<CourseDto> list(@RequestParam(required = false) String status,
                                @RequestParam(required = false) Long categoryId,
                                @RequestParam(required = false) Long instructorId,
                                @RequestParam(required = false) BigDecimal minPrice,
                                @RequestParam(required = false) BigDecimal maxPrice,
                                @RequestParam(required = false) String search,
                                @PageableDefault(size = 12, sort = "id") Pageable pageable) {
        return courseService.search(status, categoryId, instructorId, minPrice, maxPrice, search, pageable);
    }

    @GetMapping("/details")
    public List<Map<String, Object>> detailsView() {
        return analytics.findCourseDetailsView();
    }

    @GetMapping("/{id}")
    public CourseDto get(@PathVariable Long id) {
        return courseService.get(id);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','INSTRUCTOR')")
    public ResponseEntity<CourseDto> create(@Valid @RequestBody CourseRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(courseService.create(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','INSTRUCTOR')")
    public CourseDto update(@PathVariable Long id, @Valid @RequestBody CourseRequest request) {
        return courseService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','INSTRUCTOR')")
    public ResponseEntity<Void> deactivate(@PathVariable Long id) {
        courseService.deactivateOrDelete(id);
        return ResponseEntity.noContent().build();
    }
}
