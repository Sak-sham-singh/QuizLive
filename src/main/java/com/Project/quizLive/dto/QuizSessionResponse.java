package com.Project.quizLive.dto;

import com.Project.quizLive.entity.SessionStatus;
import java.time.LocalDateTime;
import java.util.UUID;

public record QuizSessionResponse(
    UUID id,
    UUID quizId,
    String quizTitle,
    String joinCode,
    SessionStatus status,
    Integer currentQuestionIndex,
    Integer totalQuestions,
    LocalDateTime startedAt,
    LocalDateTime endedAt
) {
}
