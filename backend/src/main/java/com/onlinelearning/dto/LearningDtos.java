package com.onlinelearning.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public final class LearningDtos {
    private LearningDtos() {}

    public record ProgressUpdateRequest(
            @NotNull Long learnerId,
            @NotNull Long courseId,
            @NotNull Long lessonId,
            @NotNull @Min(0) @Max(100) Integer completionPct
    ) {}

    public record LessonProgressDto(
            Long id,
            Long learnerId,
            Long courseId,
            Long lessonId,
            String lessonTitle,
            BigDecimal completionPct,
            String progressStatus,
            Instant startedAt,
            Instant completedAt
    ) {}

    public record CourseCompletionDto(
            Long learnerId,
            Long courseId,
            String courseTitle,
            BigDecimal completionPercentage,
            boolean certificateIssued,
            String certificateNumber
    ) {}

    public record QuizRequest(
            @NotNull Long courseId,
            @NotBlank @Size(max = 200) String title,
            @NotNull @DecimalMin("1.00") @DecimalMax("100.00") BigDecimal totalMarks,
            @NotNull @DecimalMin("0.00") BigDecimal passingMarks,
            @NotNull @Min(1) Integer maxAttempts,
            @Pattern(regexp = "ACTIVE|INACTIVE") String status
    ) {}

    public record QuizDto(
            Long id,
            Long courseId,
            String title,
            BigDecimal totalMarks,
            BigDecimal passingMarks,
            Integer maxAttempts,
            String status,
            Instant createdAt
    ) {}

    public record QuizQuestionRequest(
            @NotBlank @Size(max = 1000) String questionText,
            @NotBlank @Size(max = 500) String optionA,
            @NotBlank @Size(max = 500) String optionB,
            @Size(max = 500) String optionC,
            @Size(max = 500) String optionD,
            @NotBlank @Pattern(regexp = "A|B|C|D", message = "Correct option must be A, B, C, or D") String correctOption,
            @NotNull @DecimalMin("0.50") BigDecimal marks
    ) {}

    public record QuizQuestionDto(
            Long id,
            Long quizId,
            String questionText,
            String optionA,
            String optionB,
            String optionC,
            String optionD,
            String correctOption,
            BigDecimal marks
    ) {}

    public record QuizAttemptSubmitRequest(
            @NotNull Long learnerId,
            @DecimalMin("0.00") @DecimalMax("100.00") BigDecimal marksObtained,
            Map<Long, String> answers
    ) {}

    public record QuizAttemptDto(
            Long id,
            Long quizId,
            String quizTitle,
            Long learnerId,
            Instant attemptDate,
            BigDecimal marksObtained,
            BigDecimal totalMarks,
            BigDecimal passingMarks,
            boolean passed
    ) {}

    public record CertificateDto(
            Long id,
            Long learnerId,
            String learnerName,
            Long courseId,
            String courseTitle,
            String certificateNumber,
            BigDecimal completionPercentage,
            Instant issuedAt,
            String certificateStatus,
            String enrolmentStatus,
            String paymentStatus,
            BigDecimal refundAmount,
            String policyNote
    ) {}

    public record LearnerProgressSummaryDto(
            List<LessonProgressDto> lessonProgress,
            List<Map<String, Object>> courseCompletions
    ) {}
}
