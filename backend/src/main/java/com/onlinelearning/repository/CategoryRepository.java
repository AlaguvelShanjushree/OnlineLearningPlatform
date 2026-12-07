package com.onlinelearning.repository;

import com.onlinelearning.entity.Category;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CategoryRepository extends JpaRepository<Category, Long> {
    List<Category> findByStatusIgnoreCaseOrderByNameAsc(String status);
    Optional<Category> findByNameIgnoreCase(String name);

    @Query("""
           SELECT c FROM Category c
           WHERE (:status IS NULL OR UPPER(c.status) = UPPER(:status))
             AND (:search IS NULL OR LOWER(c.name) LIKE :search
                  OR LOWER(COALESCE(c.description, '')) LIKE :search)
           """)
    Page<Category> search(@Param("status") String status, @Param("search") String search, Pageable pageable);
}
