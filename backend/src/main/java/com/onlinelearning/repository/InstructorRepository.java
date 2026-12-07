package com.onlinelearning.repository;

import com.onlinelearning.entity.Instructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface InstructorRepository extends JpaRepository<Instructor, Long> {
    Optional<Instructor> findByEmailIgnoreCase(String email);

    @Query("""
           SELECT i FROM Instructor i
           WHERE (:status IS NULL OR UPPER(i.status) = UPPER(:status))
             AND (:search IS NULL OR LOWER(i.firstName) LIKE :search
                  OR LOWER(i.lastName) LIKE :search
                  OR LOWER(i.email) LIKE :search)
           """)
    Page<Instructor> search(@Param("status") String status, @Param("search") String search, Pageable pageable);
}
