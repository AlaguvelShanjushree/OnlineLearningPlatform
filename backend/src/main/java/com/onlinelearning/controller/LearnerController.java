package com.onlinelearning.controller;

import com.onlinelearning.dto.CatalogDtos.LearnerDto;
import com.onlinelearning.dto.CatalogDtos.LearnerRequest;
import com.onlinelearning.service.LearnerService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
public class LearnerController {

    private final LearnerService learnerService;

    public LearnerController(LearnerService learnerService) {
        this.learnerService = learnerService;
    }

    @GetMapping("/api/admin/learners")
    @PreAuthorize("hasRole('ADMIN')")
    public Page<LearnerDto> list(@RequestParam(required = false) String status,
                                 @RequestParam(required = false) String search,
                                 @PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return learnerService.search(status, search, pageable);
    }

    @GetMapping({"/api/admin/learners/{id}", "/api/learners/{id}"})
    @PreAuthorize("hasAnyRole('ADMIN','LEARNER')")
    public LearnerDto get(@PathVariable Long id) {
        return learnerService.get(id);
    }

    @PostMapping("/api/admin/learners")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<LearnerDto> create(@Valid @RequestBody LearnerRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(learnerService.create(request));
    }

    @PutMapping({"/api/admin/learners/{id}", "/api/learners/{id}"})
    @PreAuthorize("hasAnyRole('ADMIN','LEARNER')")
    public LearnerDto update(@PathVariable Long id, @Valid @RequestBody LearnerRequest request) {
        return learnerService.update(id, request);
    }

    @DeleteMapping("/api/admin/learners/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deactivate(@PathVariable Long id) {
        learnerService.deactivate(id);
        return ResponseEntity.noContent().build();
    }
}
