package com.onlinelearning.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "CERTIFICATES")
@Getter @Setter
public class Certificate {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "CERTIFICATE_ID")
    private Long id;
    @Column(name = "LEARNER_ID") private Long learnerId;
    @Column(name = "COURSE_ID") private Long courseId;
    @Column(name = "CERTIFICATE_NUMBER") private String certificateNumber;
    @Column(name = "COMPLETION_PERCENTAGE") private BigDecimal completionPercentage;
    @Column(name = "ISSUED_AT") private Instant issuedAt;
}
