package com.onlinelearning.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;

public final class EnrolmentDtos {
    private EnrolmentDtos() {}

    public record EnrolmentRequest(
            @NotNull(message = "Learner ID is required") Long learnerId,
            @NotNull(message = "Course ID is required") Long courseId,
            String couponCode,
            @NotBlank(message = "Payment method is required")
            @Pattern(regexp = "UPI|CARD|NET_BANKING", message = "Payment method must be UPI, CARD, or NET_BANKING")
            String paymentMethod
    ) {}

    public record EnrolmentDto(
            Long id,
            Long learnerId,
            String learnerName,
            Long courseId,
            String courseTitle,
            Long couponId,
            Instant enrolledAt,
            String status,
            BigDecimal originalAmount,
            BigDecimal discountAmount,
            BigDecimal finalAmount,
            String paymentStatus,
            BigDecimal completionPercentage
    ) {}

    public record PaymentDto(
            Long id,
            Long enrolmentId,
            String learnerName,
            String courseTitle,
            BigDecimal amount,
            String method,
            String transactionReference,
            String status,
            Instant paymentDate,
            BigDecimal refundAmount,
            Instant refundDate,
            String enrolmentStatus,
            boolean certificateIssued
    ) {}

    public record RefundRequest(
            @NotNull(message = "Refund amount is required")
            @DecimalMin(value = "0.01", message = "Refund amount must be greater than 0")
            BigDecimal refundAmount
    ) {}
}
