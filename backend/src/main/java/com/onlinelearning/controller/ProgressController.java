package com.onlinelearning.controller;

import com.onlinelearning.dto.LearningDtos.CourseCompletionDto;
import com.onlinelearning.dto.LearningDtos.LearnerProgressSummaryDto;
import com.onlinelearning.dto.LearningDtos.LessonProgressDto;
import com.onlinelearning.dto.LearningDtos.ProgressUpdateRequest;
import com.onlinelearning.service.ProgressService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/progress")
public class ProgressController {

    private final ProgressService progressService;

    public ProgressController(ProgressService progressService) {
        this.progressService = progressService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','LEARNER')")
    public LessonProgressDto update(@Valid @RequestBody ProgressUpdateRequest request) {
        return progressService.updateProgress(request);
    }

    @GetMapping("/learner/{learnerId}")
    @PreAuthorize("hasAnyRole('ADMIN','LEARNER')")
    public LearnerProgressSummaryDto forLearner(@PathVariable Long learnerId) {
        return progressService.forLearner(learnerId);
    }

    @GetMapping("/learner/{learnerId}/course/{courseId}")
    @PreAuthorize("hasAnyRole('ADMIN','LEARNER')")
    public CourseCompletionDto courseCompletion(@PathVariable Long learnerId, @PathVariable Long courseId) {
        return progressService.courseCompletion(learnerId, courseId);
    }
}
