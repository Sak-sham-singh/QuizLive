package com.Project.quizLive.repository;

import com.Project.quizLive.entity.Question;
import com.Project.quizLive.entity.User;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface QuestionRepository extends JpaRepository<Question, UUID> {
    List<Question> findByCreatedBy(User createdBy);
    Optional<Question> findByIdAndCreatedBy(UUID id, User createdBy);
}
