package com.Project.quizLive.dto;

import java.time.LocalDateTime;
import java.util.UUID;

public record QuizStartedEvent(
    String eventType,
    UUID sessionId,
    LocalDateTime startedAt
) {
}
