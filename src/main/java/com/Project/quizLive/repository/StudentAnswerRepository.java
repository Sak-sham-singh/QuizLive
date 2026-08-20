package com.Project.quizLive.repository;

import com.Project.quizLive.entity.Question;
import com.Project.quizLive.entity.QuizSession;
import com.Project.quizLive.entity.StudentAnswer;
import com.Project.quizLive.entity.User;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StudentAnswerRepository extends JpaRepository<StudentAnswer, UUID> {
    boolean existsBySessionAndStudentAndQuestion(QuizSession session, User student, Question question);
    List<StudentAnswer> findBySession(QuizSession session);
    List<StudentAnswer> findBySessionAndStudent(QuizSession session, User student);
    Optional<StudentAnswer> findBySessionAndStudentAndQuestion(QuizSession session, User student, Question question);
}
