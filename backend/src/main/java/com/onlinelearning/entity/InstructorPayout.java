package com.onlinelearning.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "INSTRUCTOR_PAYOUTS")
@Getter @Setter
public class InstructorPayout {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "PAYOUT_ID")
    private Long id;
    @Column(name = "INSTRUCTOR_ID") private Long instructorId;
    @Column(name = "PAYOUT_MONTH") private LocalDate payoutMonth;
    @Column(name = "TOTAL_REVENUE") private BigDecimal totalRevenue;
    @Column(name = "REVENUE_SHARE_PCT") private BigDecimal revenueSharePct;
    @Column(name = "REFUND_AMOUNT") private BigDecimal refundAmount;
    @Column(name = "PAYOUT_AMOUNT") private BigDecimal payoutAmount;
    @Column(name = "PAYOUT_STATUS") private String payoutStatus;
    @Column(name = "GENERATED_AT") private Instant generatedAt;
    @Column(name = "PAID_AT") private Instant paidAt;
}
