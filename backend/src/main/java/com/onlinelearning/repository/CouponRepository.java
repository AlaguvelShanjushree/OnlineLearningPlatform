package com.onlinelearning.repository;

import com.onlinelearning.entity.Coupon;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CouponRepository extends JpaRepository<Coupon, Long> {
    Optional<Coupon> findByCodeIgnoreCase(String code);
    Page<Coupon> findByStatusIgnoreCase(String status, Pageable pageable);
}
