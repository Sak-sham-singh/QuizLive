package com.Project.quizLive.dto;

import java.util.List;
import java.util.UUID;

public record LeaderboardResponse(
    UUID sessionId,
    List<LeaderboardEntryResponse> entries
) {
}
