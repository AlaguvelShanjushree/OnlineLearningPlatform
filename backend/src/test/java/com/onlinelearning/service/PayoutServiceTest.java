package com.onlinelearning.service;

import com.onlinelearning.dto.PayoutDtos.PayoutDto;
import com.onlinelearning.dto.PayoutDtos.PayoutGenerationResult;
import com.onlinelearning.entity.Instructor;
import com.onlinelearning.entity.InstructorPayout;
import com.onlinelearning.exception.BusinessRuleException;
import com.onlinelearning.exception.PayoutConflictException;
import com.onlinelearning.repository.InstructorRepository;
import com.onlinelearning.repository.OracleAnalyticsRepository;
import com.onlinelearning.repository.PayoutRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PayoutServiceTest {

    @Mock private PayoutRepository payoutRepository;
    @Mock private InstructorRepository instructorRepository;
    @Mock private OracleAnalyticsRepository analyticsRepository;

    private PayoutService payoutService;

    @BeforeEach
    void setUp() {
        payoutService = new PayoutService(payoutRepository, instructorRepository, analyticsRepository);
    }

    @Test
    void generateMonthlyPayoutBlockedWhenPaidRecordsExist() {
        LocalDate target = LocalDate.of(2026, 10, 15);
        LocalDate firstDay = LocalDate.of(2026, 10, 1);
        when(payoutRepository.countByPayoutMonthAndPayoutStatus(firstDay, "PAID")).thenReturn(1L);

        assertThrows(PayoutConflictException.class, () -> payoutService.generateMonthlyPayout(target));
        verify(analyticsRepository, never()).executeGenerateMonthlyPayout(any());
    }

    @Test
    void generateMonthlyPayoutCallsProcedureWhenNoPaidRecords() {
        LocalDate target = LocalDate.of(2026, 11, 20);
        LocalDate firstDay = LocalDate.of(2026, 11, 1);
        when(payoutRepository.countByPayoutMonthAndPayoutStatus(firstDay, "PAID")).thenReturn(0L);

        InstructorPayout row = new InstructorPayout();
        row.setId(10L);
        row.setInstructorId(1L);
        row.setPayoutMonth(firstDay);
        row.setTotalRevenue(new BigDecimal("2000.00"));
        row.setRevenueSharePct(new BigDecimal("70.00"));
        row.setRefundAmount(BigDecimal.ZERO);
        row.setPayoutAmount(new BigDecimal("1400.00"));
        row.setPayoutStatus("PENDING");
        when(payoutRepository.findByPayoutMonth(firstDay)).thenReturn(List.of(row));

        Instructor inst = new Instructor();
        inst.setId(1L);
        inst.setFirstName("Arun");
        inst.setLastName("Kumar");
        when(instructorRepository.findAllById(any())).thenReturn(List.of(inst));

        PayoutGenerationResult result = payoutService.generateMonthlyPayout(target);
        verify(analyticsRepository).executeGenerateMonthlyPayout(firstDay);
        assertEquals(firstDay, result.payoutMonth());
        assertEquals(1, result.payouts().size());
        assertEquals("Arun Kumar", result.payouts().get(0).instructorName());
    }

    @Test
    void markPaidRejectsAlreadyPaidRecord() {
        InstructorPayout paid = new InstructorPayout();
        paid.setId(5L);
        paid.setPayoutStatus("PAID");
        when(payoutRepository.findById(5L)).thenReturn(Optional.of(paid));

        assertThrows(BusinessRuleException.class, () -> payoutService.markPaid(5L));
        verify(payoutRepository, never()).save(any());
    }

    @Test
    void markPaidTransitionsPendingToPaid() {
        InstructorPayout pending = new InstructorPayout();
        pending.setId(6L);
        pending.setInstructorId(2L);
        pending.setPayoutStatus("PENDING");
        when(payoutRepository.findById(6L)).thenReturn(Optional.of(pending));
        when(payoutRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(instructorRepository.findById(2L)).thenReturn(Optional.empty());

        PayoutDto dto = payoutService.markPaid(6L);
        assertEquals("PAID", dto.payoutStatus());
        assertNotNull(dto.paidAt());
    }

    @Test
    void previewMonthlyPayoutHandlesIsoStringDateWithoutShiftingMonth() {
        LocalDate target = LocalDate.of(2026, 12, 15);
        LocalDate firstDay = LocalDate.of(2026, 12, 1);
        when(analyticsRepository.previewMonthlyPayout(firstDay)).thenReturn(List.of(
                java.util.Map.of(
                        "INSTRUCTOR_ID", 1L,
                        "INSTRUCTOR_NAME", "Arun Kumar",
                        "PAYOUT_MONTH", "2026-12-01",
                        "TOTAL_REVENUE", new BigDecimal("1800.00"),
                        "REVENUE_SHARE_PCT", new BigDecimal("70.00"),
                        "REFUND_AMOUNT", new BigDecimal("800.00"),
                        "CALCULATED_PAYOUT_AMOUNT", new BigDecimal("700.00"),
                        "EXISTING_STATUS", "PAID"
                )
        ));

        var preview = payoutService.previewMonthlyPayout(target);
        assertEquals(1, preview.size());
        assertEquals(LocalDate.of(2026, 12, 1), preview.get(0).payoutMonth());
    }
}
