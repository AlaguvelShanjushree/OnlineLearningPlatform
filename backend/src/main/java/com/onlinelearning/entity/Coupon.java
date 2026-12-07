package com.onlinelearning.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "COUPONS")
@Getter @Setter
public class Coupon {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "COUPON_ID")
    private Long id;

    @Column(name = "COUPON_CODE", nullable = false)
    private String code;

    @Column(name = "DISCOUNT_PCT", nullable = false)
    private BigDecimal discountPct;

    @Column(name = "VALID_FROM", nullable = false)
    private LocalDate validFrom;

    @Column(name = "VALID_UNTIL", nullable = false)
    private LocalDate validUntil;

    @Column(name = "USAGE_LIMIT", nullable = false)
    private Integer usageLimit;

    @Column(name = "TIMES_USED", nullable = false)
    private Integer timesUsed;

    @Column(name = "SINGLE_USE", nullable = false)
    private String singleUse;

    @Column(name = "COUPON_STATUS", nullable = false)
    private String status;
}
