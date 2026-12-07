package com.onlinelearning.repository;

import com.onlinelearning.entity.Course;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;

public interface CourseRepository extends JpaRepository<Course, Long> {
    Page<Course> findByStatus(String status, Pageable pageable);
    Page<Course> findByInstructorId(Long instructorId, Pageable pageable);
    List<Course> findByInstructorId(Long instructorId);
    boolean existsByCategoryId(Long categoryId);
    boolean existsByInstructorId(Long instructorId);

    @Query("""
           SELECT c FROM Course c
           WHERE (:status IS NULL OR UPPER(c.status) = UPPER(:status))
             AND (:categoryId IS NULL OR c.categoryId = :categoryId)
             AND (:instructorId IS NULL OR c.instructorId = :instructorId)
             AND (:minPrice IS NULL OR c.price >= :minPrice)
             AND (:maxPrice IS NULL OR c.price <= :maxPrice)
             AND (:search IS NULL OR LOWER(c.title) LIKE :search
                  OR LOWER(COALESCE(c.description, '')) LIKE :search)
           """)
    Page<Course> search(@Param("status") String status,
                        @Param("categoryId") Long categoryId,
                        @Param("instructorId") Long instructorId,
                        @Param("minPrice") BigDecimal minPrice,
                        @Param("maxPrice") BigDecimal maxPrice,
                        @Param("search") String search,
                        Pageable pageable);
}
