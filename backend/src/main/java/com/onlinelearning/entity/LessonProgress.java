package com.onlinelearning.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "LESSON_PROGRESS")
@Getter @Setter
public class LessonProgress {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "PROGRESS_ID")
    private Long id;
    @Column(name = "LEARNER_ID") private Long learnerId;
    @Column(name = "COURSE_ID") private Long courseId;
    @Column(name = "LESSON_ID") private Long lessonId;
    @Column(name = "COMPLETION_PCT") private BigDecimal completionPct;
    @Column(name = "PROGRESS_STATUS") private String progressStatus;
    @Column(name = "STARTED_AT") private Instant startedAt;
    @Column(name = "COMPLETED_AT") private Instant completedAt;
}
