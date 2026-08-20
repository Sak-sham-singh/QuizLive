package com.Project.quizLive.dto;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

public record QuestionStartedEvent(
    String eventType,
    UUID sessionId,
    int questionNumber,
    int totalQuestions,
    UUID questionId,
    String questionText,
    Map<String, String> options,
    LocalDateTime questionStartedAt,
    LocalDateTime deadline
) {
}
