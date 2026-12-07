package com.onlinelearning.repository;

import com.onlinelearning.entity.LessonProgress;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface LessonProgressRepository extends JpaRepository<LessonProgress, Long> {
    Optional<LessonProgress> findByLearnerIdAndLessonId(Long learnerId, Long lessonId);
    List<LessonProgress> findByLearnerIdAndCourseId(Long learnerId, Long courseId);
    List<LessonProgress> findByLearnerId(Long learnerId);
}
