package com.Project.quizLive.repository;

import com.Project.quizLive.entity.Quiz;
import com.Project.quizLive.entity.QuizSession;
import com.Project.quizLive.entity.User;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import com.Project.quizLive.entity.Question;
import com.Project.quizLive.entity.SessionStatus;
import java.util.Collection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface QuizSessionRepository extends JpaRepository<QuizSession, UUID> {
    Optional<QuizSession> findByJoinCode(String joinCode);
    boolean existsByJoinCode(String joinCode);
    List<QuizSession> findByQuiz(Quiz quiz);
    Optional<QuizSession> findByIdAndQuiz_Teacher(UUID id, User teacher);
    boolean existsByQuizAndStatusIn(Quiz quiz, Collection<SessionStatus> statuses);

    @Query(
        """
        select count(s) > 0 from QuizSession s
        where s.status in :statuses
          and exists (select qq.id from QuizQuestion qq where qq.quiz = s.quiz and qq.question = :question)
        """
    )
    boolean existsSessionUsingQuestion(@Param("question") Question question, @Param("statuses") Collection<SessionStatus> statuses);
}
