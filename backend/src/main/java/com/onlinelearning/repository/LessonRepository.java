package com.onlinelearning.repository;

import com.onlinelearning.entity.Lesson;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface LessonRepository extends JpaRepository<Lesson, Long> {
    List<Lesson> findByCourseIdOrderByLessonOrderAsc(Long courseId);
    long countByCourseId(Long courseId);
    Optional<Lesson> findByCourseIdAndLessonOrder(Long courseId, Integer lessonOrder);
}
