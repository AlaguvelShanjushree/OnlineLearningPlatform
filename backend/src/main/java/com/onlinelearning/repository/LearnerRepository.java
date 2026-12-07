package com.onlinelearning.repository;

import com.onlinelearning.entity.Learner;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface LearnerRepository extends JpaRepository<Learner, Long> {
    Optional<Learner> findByEmailIgnoreCase(String email);

    @Query("""
           SELECT l FROM Learner l
           WHERE (:status IS NULL OR UPPER(l.status) = UPPER(:status))
             AND (:search IS NULL OR LOWER(l.firstName) LIKE :search
                  OR LOWER(l.lastName) LIKE :search
                  OR LOWER(l.email) LIKE :search)
           """)
    Page<Learner> search(@Param("status") String status, @Param("search") String search, Pageable pageable);
}
