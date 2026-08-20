package com.Project.quizLive.dto;

import java.time.LocalDateTime;
import java.util.UUID;

public record QuestionEndedEvent(
    String eventType,
    UUID sessionId,
    UUID questionId,
    LocalDateTime endedAt
) {
}
