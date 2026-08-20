package com.Project.quizLive.dto;

import java.util.UUID;

public record LeaderboardEntryResponse(
    int rank,
    UUID studentId,
    String studentName,
    int score
) {
}
