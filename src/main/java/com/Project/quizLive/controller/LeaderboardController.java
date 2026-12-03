package com.Project.quizLive.controller;

import com.Project.quizLive.dto.LeaderboardResponse;
import com.Project.quizLive.service.LeaderboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/leaderboard")
@RequiredArgsConstructor
@Tag(name = "Leaderboard")
public class LeaderboardController {

    private final LeaderboardService leaderboardService;

    @GetMapping("/{sessionId}")
    @Operation(summary = "Get leaderboard for a quiz session")
    public LeaderboardResponse getLeaderboard(@PathVariable UUID sessionId) {
        return leaderboardService.leaderboardForCurrentUser(sessionId);
    }
}
