package com.onlinelearning.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "APP_USERS")
@Getter @Setter
public class AppUser {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "USER_ID")
    private Long id;

    @Column(name = "EMAIL", nullable = false)
    private String email;

    @Column(name = "PASSWORD_HASH", nullable = false)
    private String passwordHash;

    @Column(name = "ROLE", nullable = false)
    private String role;

    @Column(name = "LEARNER_ID")
    private Long learnerId;

    @Column(name = "INSTRUCTOR_ID")
    private Long instructorId;

    @Column(name = "ACTIVE")
    private String active;

    @Column(name = "CREATED_AT")
    private Instant createdAt;
}
