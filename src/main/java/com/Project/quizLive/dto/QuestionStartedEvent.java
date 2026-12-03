package com.Project.quizLive.dto;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

/**
 * remainingMs is measured on the server when the event is sent; clients should count down from it
 * instead of comparing deadline with their own clock, which may be set differently.
 */
public record QuestionStartedEvent(
    String eventType,
    UUID sessionId,
    int questionNumber,
    int totalQuestions,
    UUID questionId,
    String questionText,
    Map<String, String> options,
    LocalDateTime questionStartedAt,
    LocalDateTime deadline,
    int timeLimitSeconds,
    long remainingMs
) {
}
