package com.Project.quizLive.repository;

import com.Project.quizLive.entity.Question;
import com.Project.quizLive.entity.QuizSession;
import com.Project.quizLive.entity.StudentAnswer;
import com.Project.quizLive.entity.User;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface StudentAnswerRepository extends JpaRepository<StudentAnswer, UUID> {
    boolean existsBySessionAndStudentAndQuestion(QuizSession session, User student, Question question);
    List<StudentAnswer> findBySession(QuizSession session);
    List<StudentAnswer> findBySessionAndStudent(QuizSession session, User student);
    Optional<StudentAnswer> findBySessionAndStudentAndQuestion(QuizSession session, User student, Question question);

    @Query(
        """
        select new com.Project.quizLive.repository.StudentScore(
            a.student.id,
            a.student.name,
            sum(case when a.isCorrect = true then 1L else 0L end),
            count(a),
            avg(a.responseTime)
        )
        from StudentAnswer a
        where a.session = :session
        group by a.student.id, a.student.name
        """
    )
    List<StudentScore> aggregateScores(@Param("session") QuizSession session);
}
