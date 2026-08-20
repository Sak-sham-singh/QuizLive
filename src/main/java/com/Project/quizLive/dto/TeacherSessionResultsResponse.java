package com.Project.quizLive.dto;

import java.util.List;
import java.util.UUID;

public record TeacherSessionResultsResponse(
    UUID sessionId,
    int participants,
    double averageScore,
    int highestScore,
    int lowestScore,
    List<QuizResultResponse> studentResults
) {
}
