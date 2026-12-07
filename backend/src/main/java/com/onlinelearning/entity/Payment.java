package com.onlinelearning.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "PAYMENTS")
@Getter @Setter
public class Payment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "PAYMENT_ID")
    private Long id;
    @Column(name = "ENROLMENT_ID") private Long enrolmentId;
    @Column(name = "PAYMENT_AMOUNT") private BigDecimal amount;
    @Column(name = "PAYMENT_METHOD") private String method;
    @Column(name = "TRANSACTION_REFERENCE") private String transactionReference;
    @Column(name = "PAYMENT_STATUS") private String status;
    @Column(name = "PAYMENT_DATE") private Instant paymentDate;
    @Column(name = "REFUND_AMOUNT") private BigDecimal refundAmount;
    @Column(name = "REFUND_DATE") private Instant refundDate;
}
