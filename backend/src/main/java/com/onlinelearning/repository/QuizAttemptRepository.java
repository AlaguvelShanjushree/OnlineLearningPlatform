
package com.onlinelearning.repository;

import com.onlinelearning.entity.QuizAttempt;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface QuizAttemptRepository extends JpaRepository<QuizAttempt, Long> {

    List<QuizAttempt> findByQuizIdAndLearnerIdOrderByAttemptDateDesc(
            Long quizId, Long learnerId);

    List<QuizAttempt> findByQuizIdAndLearnerId(
            Long quizId, Long learnerId);

    List<QuizAttempt> findByLearnerIdOrderByAttemptDateDesc(Long learnerId);

    long countByQuizId(Long quizId);
}
