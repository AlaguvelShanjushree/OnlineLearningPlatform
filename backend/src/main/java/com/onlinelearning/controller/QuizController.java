
package com.onlinelearning.controller;

import com.onlinelearning.dto.LearningDtos.*;
import com.onlinelearning.service.QuizService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
public class QuizController {

    private final QuizService quizService;

    public QuizController(QuizService quizService) {
        this.quizService = quizService;
    }

    @GetMapping("/api/courses/{courseId}/quizzes")
    public List<QuizDto> forCourse(@PathVariable Long courseId) {
        return quizService.forCourse(courseId);
    }

    @PostMapping("/api/quizzes")
    @PreAuthorize("hasAnyRole('ADMIN','INSTRUCTOR')")
    public ResponseEntity<QuizDto> create(@Valid @RequestBody QuizRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(quizService.createQuiz(request));
    }

    @GetMapping("/api/quizzes/{quizId}/questions")
    public List<QuizQuestionDto> questions(@PathVariable Long quizId) {
        return quizService.listQuestions(quizId);
    }

    @PostMapping("/api/quizzes/{quizId}/questions")
    @PreAuthorize("hasAnyRole('ADMIN','INSTRUCTOR')")
    public ResponseEntity<QuizQuestionDto> addQuestion(
            @PathVariable Long quizId,
            @Valid @RequestBody QuizQuestionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(quizService.addQuestion(quizId, request));
    }

    @PutMapping("/api/quizzes/{quizId}/questions/{questionId}")
    @PreAuthorize("hasAnyRole('ADMIN','INSTRUCTOR')")
    public QuizQuestionDto updateQuestion(
            @PathVariable Long quizId,
            @PathVariable Long questionId,
            @Valid @RequestBody QuizQuestionRequest request) {
        return quizService.updateQuestion(quizId, questionId, request);
    }

    @DeleteMapping("/api/quizzes/{quizId}/questions/{questionId}")
    @PreAuthorize("hasAnyRole('ADMIN','INSTRUCTOR')")
    public ResponseEntity<Void> deleteQuestion(
            @PathVariable Long quizId,
            @PathVariable Long questionId) {
        quizService.deleteQuestion(quizId, questionId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/api/quizzes/{quizId}/attempts")
    @PreAuthorize("hasAnyRole('ADMIN','LEARNER')")
    public ResponseEntity<QuizAttemptDto> submit(
            @PathVariable Long quizId,
            @Valid @RequestBody QuizAttemptSubmitRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(quizService.submitAttempt(quizId, request));
    }

    @GetMapping("/api/quizzes/{quizId}/attempts/learner/{learnerId}")
    @PreAuthorize("hasAnyRole('ADMIN','LEARNER')")
    public List<QuizAttemptDto> attemptsForLearner(
            @PathVariable Long quizId,
            @PathVariable Long learnerId) {
        return quizService.attemptsForLearner(quizId, learnerId);
    }
}
