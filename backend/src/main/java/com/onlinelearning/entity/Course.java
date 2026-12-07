package com.onlinelearning.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "COURSES")
@Getter @Setter
public class Course {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "COURSE_ID")
    private Long id;
    @Column(name = "INSTRUCTOR_ID")
    private Long instructorId;
    @Column(name = "CATEGORY_ID")
    private Long categoryId;
    @Column(name = "COURSE_TITLE")
    private String title;
    @Column(name = "DESCRIPTION")
    private String description;
    @Column(name = "PRICE")
    private BigDecimal price;
    @Column(name = "COURSE_STATUS")
    private String status;
    @Column(name = "CREATED_AT")
    private Instant createdAt;
}
