
package com.onlinelearning.service;

import com.onlinelearning.dto.PayoutDtos.*;
import com.onlinelearning.entity.Instructor;
import com.onlinelearning.entity.InstructorPayout;
import com.onlinelearning.exception.BusinessRuleException;
import com.onlinelearning.exception.PayoutConflictException;
import com.onlinelearning.exception.ResourceNotFoundException;
import com.onlinelearning.repository.InstructorRepository;
import com.onlinelearning.repository.OracleAnalyticsRepository;
import com.onlinelearning.repository.PayoutRepository;
import com.onlinelearning.security.SecurityUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class PayoutService {

    private final PayoutRepository payouts;
    private final InstructorRepository instructors;
    private final OracleAnalyticsRepository analytics;

    public PayoutService(PayoutRepository payouts,
                         InstructorRepository instructors,
                         OracleAnalyticsRepository analytics) {
        this.payouts = payouts;
        this.instructors = instructors;
        this.analytics = analytics;
    }

    @Transactional(readOnly = true)
    public Page<PayoutDto> list(String status, Pageable pageable) {
        Page<InstructorPayout> page = (status == null || status.isBlank())
                ? payouts.findAll(pageable)
                : payouts.findByPayoutStatusIgnoreCase(status.trim(), pageable);
        return mapPage(page);
    }

    @Transactional(readOnly = true)
    public Page<PayoutDto> forInstructor(Long instructorId, Pageable pageable) {
        SecurityUtils.requireAdminOrSelfInstructor(instructorId);
        return mapPage(payouts.findByInstructorId(instructorId, pageable));
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> detailsView() {
        return analytics.findInstructorPayoutDetailsView();
    }

    // Returns only adjustments belonging to the requested instructor.
    @Transactional(readOnly = true)
    public List<Map<String, Object>> adjustmentsForInstructor(Long instructorId) {
        SecurityUtils.requireAdminOrSelfInstructor(instructorId);
        return analytics.getInstructorPayoutAdjustments(instructorId);
    }

    @Transactional(readOnly = true)
    public List<PayoutPreviewRow> previewMonthlyPayout(LocalDate month) {
        LocalDate firstDay = month.withDayOfMonth(1);
        return analytics.previewMonthlyPayout(firstDay).stream()
                .map(row -> new PayoutPreviewRow(
                        ((Number) row.get("INSTRUCTOR_ID")).longValue(),
                        (String) row.get("INSTRUCTOR_NAME"),
                        toLocalDate(row.get("PAYOUT_MONTH")),
                        (BigDecimal) row.get("TOTAL_REVENUE"),
                        (BigDecimal) row.get("REVENUE_SHARE_PCT"),
                        (BigDecimal) row.get("REFUND_AMOUNT"),
                        (BigDecimal) row.get("CALCULATED_PAYOUT_AMOUNT"),
                        (String) row.get("EXISTING_STATUS")
                ))
                .toList();
    }

    @Transactional
    public PayoutGenerationResult generateMonthlyPayout(LocalDate month) {
        LocalDate firstDay = month.withDayOfMonth(1);
        long alreadyPaid = payouts.countByPayoutMonthAndPayoutStatus(firstDay, "PAID");

        if (alreadyPaid > 0) {
            throw new PayoutConflictException(
                    "Monthly payouts for " + firstDay.getYear() + "-"
                    + String.format("%02d", firstDay.getMonthValue())
                    + " already contain " + alreadyPaid + " PAID record(s). "
                    + "Running GENERATE_MONTHLY_PAYOUT would overwrite PAID records unless migration 002_safe_payout_guard.sql is applied."
            );
        }

        analytics.executeGenerateMonthlyPayout(firstDay);
        List<InstructorPayout> generated = payouts.findByPayoutMonth(firstDay);

        Map<Long, Instructor> instructorMap = instructors.findAllById(
                generated.stream()
                        .map(InstructorPayout::getInstructorId)
                        .collect(Collectors.toSet())
        ).stream().collect(Collectors.toMap(
                Instructor::getId,
                Function.identity()
        ));

        List<PayoutDto> dtos = generated.stream()
                .map(p -> toDto(p, instructorMap.get(p.getInstructorId())))
                .toList();

        return new PayoutGenerationResult(
                firstDay,
                "Monthly payout generation completed safely.",
                dtos
        );
    }

    @Transactional
    public PayoutDto markPaid(Long payoutId) {
        InstructorPayout payout = payouts.findById(payoutId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Payout record not found: " + payoutId));

        if ("PAID".equalsIgnoreCase(payout.getPayoutStatus())) {
            throw new BusinessRuleException("This payout is already marked as PAID.");
        }

        payout.setPayoutStatus("PAID");
        payout.setPaidAt(Instant.now());
        payout = payouts.save(payout);

        Instructor instructor = instructors.findById(payout.getInstructorId()).orElse(null);
        return toDto(payout, instructor);
    }

    private Page<PayoutDto> mapPage(Page<InstructorPayout> page) {
        Map<Long, Instructor> instructorMap = instructors.findAllById(
                page.getContent().stream()
                        .map(InstructorPayout::getInstructorId)
                        .collect(Collectors.toSet())
        ).stream().collect(Collectors.toMap(
                Instructor::getId,
                Function.identity()
        ));

        return page.map(p -> toDto(p, instructorMap.get(p.getInstructorId())));
    }

    private PayoutDto toDto(InstructorPayout p, Instructor i) {
        String name = i == null
                ? "Instructor #" + p.getInstructorId()
                : i.getFirstName() + " " + i.getLastName();

        return new PayoutDto(
                p.getId(),
                p.getInstructorId(),
                name,
                p.getPayoutMonth(),
                p.getTotalRevenue(),
                p.getRevenueSharePct(),
                p.getRefundAmount(),
                p.getPayoutAmount(),
                p.getPayoutStatus(),
                p.getGeneratedAt(),
                p.getPaidAt()
        );
    }

    private LocalDate toLocalDate(Object obj) {
        if (obj instanceof java.sql.Date d) {
            return d.toLocalDate();
        }
        if (obj instanceof Timestamp ts) {
            return ts.toLocalDateTime().toLocalDate();
        }
        if (obj instanceof LocalDate ld) {
            return ld;
        }
        if (obj instanceof String s && !s.isBlank()) {
            return LocalDate.parse(s.substring(0, 10));
        }
        return null;
    }
}
