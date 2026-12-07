package com.onlinelearning.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "ENROLMENTS")
@Getter @Setter
public class Enrolment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ENROLMENT_ID")
    private Long id;
    @Column(name = "LEARNER_ID") private Long learnerId;
    @Column(name = "COURSE_ID") private Long courseId;
    @Column(name = "COUPON_ID") private Long couponId;
    @Column(name = "ENROLLED_AT") private Instant enrolledAt;
    @Column(name = "ENROLMENT_STATUS") private String status;
    @Column(name = "ORIGINAL_AMOUNT") private BigDecimal originalAmount;
    @Column(name = "DISCOUNT_AMOUNT") private BigDecimal discountAmount;
    @Column(name = "FINAL_AMOUNT") private BigDecimal finalAmount;
    @Column(name = "PAYMENT_STATUS") private String paymentStatus;
}
