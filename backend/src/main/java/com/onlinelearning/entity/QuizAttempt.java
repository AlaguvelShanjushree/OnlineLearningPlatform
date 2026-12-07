package com.onlinelearning.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "QUIZ_ATTEMPTS")
@Getter @Setter
public class QuizAttempt {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ATTEMPT_ID")
    private Long id;
    @Column(name = "QUIZ_ID") private Long quizId;
    @Column(name = "LEARNER_ID") private Long learnerId;
    @Column(name = "ATTEMPT_DATE") private Instant attemptDate;
    @Column(name = "MARKS_OBTAINED") private BigDecimal marksObtained;
}
