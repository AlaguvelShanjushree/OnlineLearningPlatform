package com.onlinelearning.service;

import com.onlinelearning.dto.LearningDtos.*;
import com.onlinelearning.entity.Course;
import com.onlinelearning.entity.Quiz;
import com.onlinelearning.entity.QuizAttempt;
import com.onlinelearning.entity.QuizQuestion;
import com.onlinelearning.exception.BusinessRuleException;
import com.onlinelearning.exception.ResourceNotFoundException;
import com.onlinelearning.repository.*;
import com.onlinelearning.security.SecurityUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;
import java.util.Map;

@Service
public class QuizService {

    private final QuizRepository quizzes;
    private final QuizQuestionRepository questions;
    private final QuizAttemptRepository attempts;
    private final CourseRepository courses;
    private final EnrolmentRepository enrolments;
    private final OracleAnalyticsRepository analytics;
    private final CourseService courseService;

    public QuizService(QuizRepository quizzes,
                       QuizQuestionRepository questions,
                       QuizAttemptRepository attempts,
                       CourseRepository courses,
                       EnrolmentRepository enrolments,
                       OracleAnalyticsRepository analytics,
                       CourseService courseService) {
        this.quizzes = quizzes;
        this.questions = questions;
        this.attempts = attempts;
        this.courses = courses;
        this.enrolments = enrolments;
        this.analytics = analytics;
        this.courseService = courseService;
    }

    @Transactional(readOnly = true)
    public List<QuizDto> forCourse(Long courseId) {
        if (!courses.existsById(courseId)) {
            throw new ResourceNotFoundException("Course not found: " + courseId);
        }
        return quizzes.findByCourseId(courseId).stream().map(this::toDto).toList();
    }

    @Transactional
    public QuizDto createQuiz(QuizRequest request) {
        Course course = courses.findById(request.courseId())
                .orElseThrow(() -> new ResourceNotFoundException("Course not found: " + request.courseId()));
        courseService.enforceCourseOwnership(course);

        if (request.passingMarks().compareTo(request.totalMarks()) > 0) {
            throw new BusinessRuleException("Passing marks cannot exceed total marks.");
        }
        Quiz quiz = new Quiz();
        quiz.setCourseId(course.getId());
        quiz.setTitle(request.title().trim());
        quiz.setTotalMarks(request.totalMarks());
        quiz.setPassingMarks(request.passingMarks());
        quiz.setMaxAttempts(request.maxAttempts());
        quiz.setStatus(request.status() == null ? "ACTIVE" : request.status().toUpperCase());
        quiz.setCreatedAt(Instant.now());
        return toDto(quizzes.save(quiz));
    }

    @Transactional(readOnly = true)
    public List<QuizQuestionDto> listQuestions(Long quizId) {
        if (!quizzes.existsById(quizId)) {
            throw new ResourceNotFoundException("Quiz not found: " + quizId);
        }
        if (!analytics.tableExists("QUIZ_QUESTIONS")) {
            return List.of();
        }
        boolean includeAnswer = !SecurityUtils.currentUser().isLearner();
        return questions.findByQuizIdOrderByIdAsc(quizId).stream()
                .map(q -> new QuizQuestionDto(
                        q.getId(), q.getQuizId(), q.getQuestionText(),
                        q.getOptionA(), q.getOptionB(), q.getOptionC(), q.getOptionD(),
                        includeAnswer ? q.getCorrectOption() : null,
                        q.getMarks()))
                .toList();
    }

    @Transactional
    public QuizQuestionDto addQuestion(Long quizId, QuizQuestionRequest request) {
        if (!analytics.tableExists("QUIZ_QUESTIONS")) {
            throw new BusinessRuleException("QUIZ_QUESTIONS table is not yet created. Run migration 001_add_application_auth_and_quiz_support.sql first.");
        }
        Quiz quiz = quizzes.findById(quizId)
                .orElseThrow(() -> new ResourceNotFoundException("Quiz not found: " + quizId));
        Course course = courses.findById(quiz.getCourseId())
                .orElseThrow(() -> new ResourceNotFoundException("Course not found: " + quiz.getCourseId()));
        courseService.enforceCourseOwnership(course);

        QuizQuestion q = new QuizQuestion();
        q.setQuizId(quizId);
        q.setQuestionText(request.questionText().trim());
        q.setOptionA(request.optionA().trim());
        q.setOptionB(request.optionB().trim());
        q.setOptionC(request.optionC() == null ? null : request.optionC().trim());
        q.setOptionD(request.optionD() == null ? null : request.optionD().trim());
        q.setCorrectOption(request.correctOption().toUpperCase());
        q.setMarks(request.marks());
        q = questions.save(q);
        return new QuizQuestionDto(q.getId(), q.getQuizId(), q.getQuestionText(),
                q.getOptionA(), q.getOptionB(), q.getOptionC(), q.getOptionD(),
                q.getCorrectOption(), q.getMarks());
    }


    @Transactional
    public QuizQuestionDto updateQuestion(
            Long quizId,
            Long questionId,
            QuizQuestionRequest request) {

        Quiz quiz = quizzes.findById(quizId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Quiz not found: " + quizId));

        Course course = courses.findById(quiz.getCourseId())
                .orElseThrow(() ->
                        new ResourceNotFoundException("Course not found: " + quiz.getCourseId()));

        courseService.enforceCourseOwnership(course);

        if (attempts.countByQuizId(quizId) > 0) {
            throw new BusinessRuleException(
                    "Questions cannot be edited because learners have already attempted this quiz.");
        }

        QuizQuestion q = questions.findById(questionId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Question not found: " + questionId));

        if (!quizId.equals(q.getQuizId())) {
            throw new BusinessRuleException(
                    "This question does not belong to the selected quiz.");
        }

        q.setQuestionText(request.questionText().trim());
        q.setOptionA(request.optionA().trim());
        q.setOptionB(request.optionB().trim());
        q.setOptionC(request.optionC() == null || request.optionC().isBlank()
                ? null : request.optionC().trim());
        q.setOptionD(request.optionD() == null || request.optionD().isBlank()
                ? null : request.optionD().trim());
        q.setCorrectOption(request.correctOption().toUpperCase());
        q.setMarks(request.marks());

        q = questions.save(q);

        return new QuizQuestionDto(
                q.getId(), q.getQuizId(), q.getQuestionText(),
                q.getOptionA(), q.getOptionB(), q.getOptionC(), q.getOptionD(),
                q.getCorrectOption(), q.getMarks());
    }

    @Transactional
    public void deleteQuestion(Long quizId, Long questionId) {

        Quiz quiz = quizzes.findById(quizId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Quiz not found: " + quizId));

        Course course = courses.findById(quiz.getCourseId())
                .orElseThrow(() ->
                        new ResourceNotFoundException("Course not found: " + quiz.getCourseId()));

        courseService.enforceCourseOwnership(course);

        if (attempts.countByQuizId(quizId) > 0) {
            throw new BusinessRuleException(
                    "Questions cannot be deleted because learners have already attempted this quiz.");
        }

        QuizQuestion question = questions.findById(questionId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Question not found: " + questionId));

        if (!quizId.equals(question.getQuizId())) {
            throw new BusinessRuleException(
                    "This question does not belong to the selected quiz.");
        }

        questions.delete(question);
    }

    @Transactional
    public QuizAttemptDto submitAttempt(Long quizId, QuizAttemptSubmitRequest request) {
        SecurityUtils.requireAdminOrSelfLearner(request.learnerId());

        Quiz quiz = quizzes.findById(quizId)
                .orElseThrow(() -> new ResourceNotFoundException("Quiz not found: " + quizId));
        if (!"ACTIVE".equalsIgnoreCase(quiz.getStatus())) {
            throw new BusinessRuleException("Quiz is currently inactive.");
        }
        var enrolment = enrolments.findByLearnerIdAndCourseId(request.learnerId(), quiz.getCourseId())
                .orElseThrow(() -> new BusinessRuleException("Learner must be enrolled in the course before attempting its quiz."));
        if ("CANCELLED".equalsIgnoreCase(enrolment.getStatus())) {
            throw new BusinessRuleException("Cannot attempt quiz for a cancelled enrolment.");
        }

        List<QuizAttempt> prior = attempts.findByQuizIdAndLearnerId(quizId, request.learnerId());
        if (prior.size() >= quiz.getMaxAttempts()) {
            throw new BusinessRuleException("Maximum quiz attempts (" + quiz.getMaxAttempts() + ") exceeded.");
        }

        BigDecimal marksObtained = resolveMarks(quiz, request);
        if (marksObtained.compareTo(BigDecimal.ZERO) < 0
                || marksObtained.compareTo(quiz.getTotalMarks()) > 0
                || marksObtained.compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new BusinessRuleException("Marks obtained must be between 0 and " + quiz.getTotalMarks() + " (max 100).");
        }

        QuizAttempt attempt = new QuizAttempt();
        attempt.setQuizId(quizId);
        attempt.setLearnerId(request.learnerId());
        attempt.setMarksObtained(marksObtained);
        attempt.setAttemptDate(Instant.now());
        attempt = attempts.save(attempt);

        return toAttemptDto(attempt, quiz);
    }

    @Transactional(readOnly = true)
    public List<QuizAttemptDto> attemptsForLearner(Long quizId, Long learnerId) {
        SecurityUtils.requireAdminOrSelfLearner(learnerId);
        Quiz quiz = quizzes.findById(quizId)
                .orElseThrow(() -> new ResourceNotFoundException("Quiz not found: " + quizId));
        return attempts.findByQuizIdAndLearnerIdOrderByAttemptDateDesc(quizId, learnerId).stream()
                .map(a -> toAttemptDto(a, quiz))
                .toList();
    }


private BigDecimal resolveMarks(Quiz quiz, QuizAttemptSubmitRequest request) {

    // Learners cannot enter their own marks.
    if (SecurityUtils.currentUser().isLearner()) {
        if (request.marksObtained() != null) {
            throw new BusinessRuleException(
                    "Learners cannot submit marks directly. Submit your answers."
            );
        }

        if (request.answers() == null || request.answers().isEmpty()) {
            throw new BusinessRuleException(
                    "Please answer the quiz questions before submitting."
            );
        }
    }

    if (request.answers() != null && !request.answers().isEmpty()
            && analytics.tableExists("QUIZ_QUESTIONS")) {

        List<QuizQuestion> quizQuestions =
                questions.findByQuizIdOrderByIdAsc(quiz.getId());

        if (!quizQuestions.isEmpty()) {
            BigDecimal earned = BigDecimal.ZERO;
            BigDecimal totalPossible = BigDecimal.ZERO;
            Map<Long, String> submitted = request.answers();

            // Validate submitted question IDs and answer options.
            for (Map.Entry<Long, String> entry : submitted.entrySet()) {
                QuizQuestion question = quizQuestions.stream()
                        .filter(q -> q.getId().equals(entry.getKey()))
                        .findFirst()
                        .orElseThrow(() -> new BusinessRuleException(
                                "Invalid question submitted."
                        ));

                String choice = entry.getValue();

                if (choice == null || !choice.matches("(?i)[A-D]")) {
                    throw new BusinessRuleException("Invalid answer option.");
                }

                String selected = choice.toUpperCase();

                boolean optionExists = switch (selected) {
                    case "A" -> question.getOptionA() != null;
                    case "B" -> question.getOptionB() != null;
                    case "C" -> question.getOptionC() != null;
                    case "D" -> question.getOptionD() != null;
                    default -> false;
                };

                if (!optionExists) {
                    throw new BusinessRuleException(
                            "Selected option does not exist for this question."
                    );
                }
            }

            // Calculate marks using correct answers stored in Oracle.
            for (QuizQuestion q : quizQuestions) {
                totalPossible = totalPossible.add(q.getMarks());

                String chosen = submitted.get(q.getId());

                if (chosen != null &&
                        q.getCorrectOption().equalsIgnoreCase(chosen.trim())) {
                    earned = earned.add(q.getMarks());
                }
            }

            if (totalPossible.compareTo(BigDecimal.ZERO) > 0) {
                return earned.multiply(quiz.getTotalMarks())
                        .divide(totalPossible, 2, RoundingMode.HALF_UP);
            }
        }
    }

    // Manual marks fallback remains available for authorized non-learners.
    if (request.marksObtained() == null) {
        throw new BusinessRuleException(
                "Either answers or marksObtained must be provided."
        );
    }

    return request.marksObtained().setScale(2, RoundingMode.HALF_UP);
}
    private QuizDto toDto(Quiz q) {
        return new QuizDto(q.getId(), q.getCourseId(), q.getTitle(),
                q.getTotalMarks(), q.getPassingMarks(), q.getMaxAttempts(),
                q.getStatus(), q.getCreatedAt());
    }

    private QuizAttemptDto toAttemptDto(QuizAttempt a, Quiz q) {
        boolean passed = a.getMarksObtained().compareTo(q.getPassingMarks()) >= 0;
        return new QuizAttemptDto(a.getId(), a.getQuizId(), q.getTitle(), a.getLearnerId(),
                a.getAttemptDate(), a.getMarksObtained(), q.getTotalMarks(), q.getPassingMarks(), passed);
    }
}
