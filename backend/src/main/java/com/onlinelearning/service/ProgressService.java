package com.onlinelearning.service;

import com.onlinelearning.dto.LearningDtos.*;
import com.onlinelearning.entity.*;
import com.onlinelearning.exception.BusinessRuleException;
import com.onlinelearning.exception.ResourceNotFoundException;
import com.onlinelearning.repository.*;
import com.onlinelearning.security.SecurityUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ProgressService {

    private final LessonProgressRepository progressRepo;
    private final EnrolmentRepository enrolments;
    private final LessonRepository lessons;
    private final CourseRepository courses;
    private final CertificateRepository certificates;
    private final OracleAnalyticsRepository analytics;

    public ProgressService(LessonProgressRepository progressRepo,
                           EnrolmentRepository enrolments,
                           LessonRepository lessons,
                           CourseRepository courses,
                           CertificateRepository certificates,
                           OracleAnalyticsRepository analytics) {
        this.progressRepo = progressRepo;
        this.enrolments = enrolments;
        this.lessons = lessons;
        this.courses = courses;
        this.certificates = certificates;
        this.analytics = analytics;
    }

    @Transactional
    public LessonProgressDto updateProgress(ProgressUpdateRequest request) {
        SecurityUtils.requireAdminOrSelfLearner(request.learnerId());

        Enrolment enrolment = enrolments.findByLearnerIdAndCourseId(request.learnerId(), request.courseId())
                .orElseThrow(() -> new BusinessRuleException("Learner is not enrolled in this course."));
        if ("CANCELLED".equalsIgnoreCase(enrolment.getStatus())) {
            throw new BusinessRuleException("Cannot update progress for a cancelled enrolment.");
        }

        Lesson lesson = lessons.findById(request.lessonId())
                .orElseThrow(() -> new ResourceNotFoundException("Lesson not found: " + request.lessonId()));
        if (!lesson.getCourseId().equals(request.courseId())) {
            throw new BusinessRuleException("Lesson does not belong to the specified course.");
        }

        // TRG_ISSUE_CERTIFICATE is defined FOR UPDATE OF COMPLETION_PCT ON LESSON_PROGRESS.
        // If no row exists yet, insert at 0% first and flush so the subsequent UPDATE fires the trigger.
        LessonProgress record = progressRepo.findByLearnerIdAndLessonId(request.learnerId(), request.lessonId())
                .orElseGet(() -> {
                    LessonProgress initial = new LessonProgress();
                    initial.setLearnerId(request.learnerId());
                    initial.setCourseId(request.courseId());
                    initial.setLessonId(request.lessonId());
                    initial.setCompletionPct(BigDecimal.ZERO);
                    initial.setProgressStatus("NOT_STARTED");
                    initial.setStartedAt(Instant.now());
                    return progressRepo.saveAndFlush(initial);
                });

        int pct = request.completionPct();
        record.setCompletionPct(BigDecimal.valueOf(pct));
        if (pct == 100) {
            record.setProgressStatus("COMPLETED");
            if (record.getStartedAt() == null) record.setStartedAt(Instant.now());
            record.setCompletedAt(Instant.now());
        } else if (pct > 0) {
            record.setProgressStatus("IN_PROGRESS");
            if (record.getStartedAt() == null) record.setStartedAt(Instant.now());
            record.setCompletedAt(null);
        } else {
            record.setProgressStatus("NOT_STARTED");
            record.setCompletedAt(null);
        }
        record = progressRepo.saveAndFlush(record);

        // Sync enrolment status to COMPLETED when Oracle COURSE_COMPLETION reaches 100%.
        BigDecimal coursePct = analytics.getCourseCompletionPercentage(request.learnerId(), request.courseId());
        if (coursePct.compareTo(BigDecimal.valueOf(100)) >= 0 && !"COMPLETED".equalsIgnoreCase(enrolment.getStatus())) {
            enrolment.setStatus("COMPLETED");
            enrolments.save(enrolment);
        }

        return toDto(record, lesson.getTitle());
    }

    @Transactional(readOnly = true)
    public LearnerProgressSummaryDto forLearner(Long learnerId) {
        SecurityUtils.requireAdminOrSelfLearner(learnerId);
        List<LessonProgress> list = progressRepo.findByLearnerId(learnerId);
        Map<Long, Lesson> lessonMap = lessons.findAllById(
                list.stream().map(LessonProgress::getLessonId).collect(Collectors.toSet()))
                .stream().collect(Collectors.toMap(Lesson::getId, Function.identity()));

        List<LessonProgressDto> dtos = list.stream()
                .map(lp -> toDto(lp, lessonMap.get(lp.getLessonId()) == null
                        ? null : lessonMap.get(lp.getLessonId()).getTitle()))
                .toList();
        List<Map<String, Object>> completions = analytics.findLearnerCompletionsView(learnerId);
        return new LearnerProgressSummaryDto(dtos, completions);
    }

    @Transactional(readOnly = true)
    public CourseCompletionDto courseCompletion(Long learnerId, Long courseId) {
        SecurityUtils.requireAdminOrSelfLearner(learnerId);
        Course course = courses.findById(courseId)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found: " + courseId));
        BigDecimal pct = analytics.getCourseCompletionPercentage(learnerId, courseId);
        Optional<Certificate> cert = certificates.findByLearnerIdAndCourseId(learnerId, courseId);
        return new CourseCompletionDto(
                learnerId,
                courseId,
                course.getTitle(),
                pct,
                cert.isPresent(),
                cert.map(Certificate::getCertificateNumber).orElse(null)
        );
    }

    private LessonProgressDto toDto(LessonProgress lp, String lessonTitle) {
        return new LessonProgressDto(
                lp.getId(), lp.getLearnerId(), lp.getCourseId(), lp.getLessonId(),
                lessonTitle, lp.getCompletionPct(), lp.getProgressStatus(),
                lp.getStartedAt(), lp.getCompletedAt()
        );
    }
}
