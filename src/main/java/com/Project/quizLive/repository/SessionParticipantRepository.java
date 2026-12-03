package com.Project.quizLive.repository;

import com.Project.quizLive.entity.QuizSession;
import com.Project.quizLive.entity.SessionParticipant;
import com.Project.quizLive.entity.User;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SessionParticipantRepository extends JpaRepository<SessionParticipant, UUID> {
    Optional<SessionParticipant> findBySessionAndStudent(QuizSession session, User student);

    @Query("select p from SessionParticipant p join fetch p.student where p.session = :session")
    List<SessionParticipant> findWithStudentBySession(@Param("session") QuizSession session);
}
