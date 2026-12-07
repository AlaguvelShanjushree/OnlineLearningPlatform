package com.onlinelearning.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "QUIZZES")
@Getter @Setter
public class Quiz {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "QUIZ_ID")
    private Long id;

    @Column(name = "COURSE_ID", nullable = false)
    private Long courseId;

    @Column(name = "QUIZ_TITLE", nullable = false)
    private String title;

    @Column(name = "TOTAL_MARKS", nullable = false)
    private BigDecimal totalMarks;

    @Column(name = "PASSING_MARKS", nullable = false)
    private BigDecimal passingMarks;

    @Column(name = "MAX_ATTEMPTS", nullable = false)
    private Integer maxAttempts;

    @Column(name = "QUIZ_STATUS", nullable = false)
    private String status;

    @Column(name = "CREATED_AT", nullable = false)
    private Instant createdAt;
}
