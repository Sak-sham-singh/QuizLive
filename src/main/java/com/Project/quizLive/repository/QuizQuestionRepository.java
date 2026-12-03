package com.Project.quizLive.repository;

import com.Project.quizLive.entity.Question;
import com.Project.quizLive.entity.Quiz;
import com.Project.quizLive.entity.QuizQuestion;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface QuizQuestionRepository extends JpaRepository<QuizQuestion, UUID> {
    List<QuizQuestion> findByQuizOrderByQuestionOrderAsc(Quiz quiz);
    boolean existsByQuestion(Question question);
    void deleteByQuiz(Quiz quiz);
    long countByQuiz(Quiz quiz);
    Optional<QuizQuestion> findByQuizAndQuestionOrder(Quiz quiz, Integer questionOrder);
}
