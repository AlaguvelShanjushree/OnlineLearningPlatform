package com.onlinelearning.repository;

import com.onlinelearning.entity.Payment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    List<Payment> findByEnrolmentId(Long enrolmentId);
    Page<Payment> findByStatusIgnoreCase(String status, Pageable pageable);
    Optional<Payment> findByTransactionReference(String transactionReference);
}
