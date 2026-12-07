package com.onlinelearning.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "LESSONS")
@Getter @Setter
public class Lesson {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "LESSON_ID")
    private Long id;
    @Column(name = "COURSE_ID")
    private Long courseId;
    @Column(name = "LESSON_TITLE")
    private String title;
    @Column(name = "LESSON_DESCRIPTION")
    private String description;
    @Column(name = "LESSON_ORDER")
    private Integer lessonOrder;
    @Column(name = "DURATION_MINUTES")
    private Integer durationMinutes;
    @Column(name = "CREATED_AT")
    private Instant createdAt;
}
