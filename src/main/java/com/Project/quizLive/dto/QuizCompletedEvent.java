package com.Project.quizLive.dto;

import java.time.LocalDateTime;
import java.util.UUID;

public record QuizCompletedEvent(
    String eventType,
    UUID sessionId,
    LocalDateTime endedAt,
    LeaderboardResponse leaderboard
) {
}
