package com.onlinelearning.dto;

import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class PayoutDtos {
    private PayoutDtos() {}

    public record GeneratePayoutRequest(@NotNull(message = "Payout month is required") LocalDate payoutMonth) {}

    public record PayoutDto(
            Long id,
            Long instructorId,
            String instructorName,
            LocalDate payoutMonth,
            BigDecimal totalRevenue,
            BigDecimal revenueSharePct,
            BigDecimal refundAmount,
            BigDecimal payoutAmount,
            String payoutStatus,
            Instant generatedAt,
            Instant paidAt
    ) {}

    public record PayoutPreviewRow(
            Long instructorId,
            String instructorName,
            LocalDate payoutMonth,
            BigDecimal totalRevenue,
            BigDecimal revenueSharePct,
            BigDecimal refundAmount,
            BigDecimal calculatedPayoutAmount,
            String existingStatus
    ) {}

    public record PayoutGenerationResult(
            LocalDate payoutMonth,
            String message,
            List<PayoutDto> payouts
    ) {}
}
