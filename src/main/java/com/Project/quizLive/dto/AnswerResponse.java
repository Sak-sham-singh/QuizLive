package com.Project.quizLive.dto;

import java.time.LocalDateTime;
import java.util.UUID;

public record AnswerResponse(
    UUID id,
    UUID sessionId,
    UUID questionId,
    UUID studentId,
    boolean correct,
    long responseTime,
    LocalDateTime answeredAt
) {
}
