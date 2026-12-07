package com.onlinelearning.repository;

import com.onlinelearning.entity.Enrolment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface EnrolmentRepository extends JpaRepository<Enrolment, Long> {
    Optional<Enrolment> findByLearnerIdAndCourseId(Long learnerId, Long courseId);
    boolean existsByLearnerIdAndCourseId(Long learnerId, Long courseId);
    List<Enrolment> findByLearnerId(Long learnerId);
    Page<Enrolment> findByLearnerId(Long learnerId, Pageable pageable);
    Page<Enrolment> findByCourseId(Long courseId, Pageable pageable);
    List<Enrolment> findByCourseId(Long courseId);

    @Query("""
           SELECT e FROM Enrolment e
           WHERE (:status IS NULL OR UPPER(e.status) = UPPER(:status))
             AND (:paymentStatus IS NULL OR UPPER(e.paymentStatus) = UPPER(:paymentStatus))
             AND (:courseId IS NULL OR e.courseId = :courseId)
             AND (:learnerId IS NULL OR e.learnerId = :learnerId)
           """)
    Page<Enrolment> search(@Param("status") String status,
                           @Param("paymentStatus") String paymentStatus,
                           @Param("courseId") Long courseId,
                           @Param("learnerId") Long learnerId,
                           Pageable pageable);
}
