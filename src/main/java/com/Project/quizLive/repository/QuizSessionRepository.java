package com.Project.quizLive.repository;

import com.Project.quizLive.entity.Quiz;
import com.Project.quizLive.entity.QuizSession;
import com.Project.quizLive.entity.User;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface QuizSessionRepository extends JpaRepository<QuizSession, UUID> {
    Optional<QuizSession> findByJoinCode(String joinCode);
    boolean existsByJoinCode(String joinCode);
    List<QuizSession> findByQuiz(Quiz quiz);
    Optional<QuizSession> findByIdAndQuiz_Teacher(UUID id, User teacher);
}
