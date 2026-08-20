package com.Project.quizLive.dto;

public record LeaderboardUpdatedEvent(
    String eventType,
    LeaderboardResponse leaderboard
) {
}
