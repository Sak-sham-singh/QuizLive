package com.Project.quizLive.repository;

import com.Project.quizLive.entity.Quiz;
import com.Project.quizLive.entity.User;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface QuizRepository extends JpaRepository<Quiz, UUID> {
    List<Quiz> findByTeacher(User teacher);
    Optional<Quiz> findByIdAndTeacher(UUID id, User teacher);
}
