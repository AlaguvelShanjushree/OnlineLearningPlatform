package com.onlinelearning.repository;

import com.onlinelearning.entity.Certificate;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CertificateRepository extends JpaRepository<Certificate, Long> {
    List<Certificate> findByLearnerIdOrderByIssuedAtDesc(Long learnerId);
    List<Certificate> findByLearnerId(Long learnerId);
    Optional<Certificate> findByLearnerIdAndCourseId(Long learnerId, Long courseId);
    Optional<Certificate> findByCertificateNumber(String certificateNumber);
}
