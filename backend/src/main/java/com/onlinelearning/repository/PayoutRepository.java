package com.onlinelearning.repository;

import com.onlinelearning.entity.InstructorPayout;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface PayoutRepository extends JpaRepository<InstructorPayout, Long> {
    List<InstructorPayout> findByInstructorIdOrderByPayoutMonthDesc(Long instructorId);
    Page<InstructorPayout> findByInstructorId(Long instructorId, Pageable pageable);
    Page<InstructorPayout> findByPayoutStatusIgnoreCase(String payoutStatus, Pageable pageable);
    List<InstructorPayout> findByPayoutMonth(LocalDate payoutMonth);
    long countByPayoutMonthAndPayoutStatus(LocalDate payoutMonth, String payoutStatus);
}
