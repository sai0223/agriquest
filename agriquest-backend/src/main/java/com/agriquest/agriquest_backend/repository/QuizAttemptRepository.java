package com.agriquest.agriquest_backend.repository;

import com.agriquest.agriquest_backend.entity.QuizAttempt;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface QuizAttemptRepository extends JpaRepository<QuizAttempt, Long> {
    interface Grade {
        Long getQuizId();
        String getCategory();
        int getScore();
    }
    @org.springframework.data.jpa.repository.Query("select a.quiz.id as quizId, a.quiz.topic.category as category, a.score as score from QuizAttempt a where a.user.id=:userId order by a.completedAt desc,a.id desc")
    List<Grade> recentGrades(Long userId,org.springframework.data.domain.Pageable page);

    interface Summary {
        long getAttempts();
        Integer getBest();
        long getDistinctQuizzes();
    }

    @org.springframework.data.jpa.repository.Query("select count(a) as attempts, max(a.score) as best, count(distinct a.quiz.id) as distinctQuizzes from QuizAttempt a where a.user.id = :userId")
    Summary summarize(Long userId);

    List<QuizAttempt> findByUserId(Long userId);
    List<QuizAttempt> findByUserIdAndQuizId(Long userId, Long quizId);
    boolean existsByUserIdAndQuizId(Long userId, Long quizId);
}
