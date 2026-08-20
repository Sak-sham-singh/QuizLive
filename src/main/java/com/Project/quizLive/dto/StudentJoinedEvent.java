package com.Project.quizLive.dto;

import java.time.LocalDateTime;
import java.util.UUID;

public record StudentJoinedEvent(
    String eventType,
    UUID sessionId,
    UUID studentId,
    String studentName,
    LocalDateTime joinedAt
) {
}
