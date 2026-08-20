package com.Project.quizLive.dto;

import java.util.UUID;

public record QuizResultResponse(
    UUID sessionId,
    UUID studentId,
    String studentName,
    int score,
    int rank,
    int totalQuestions,
    int correctAnswers,
    int wrongAnswers,
    double accuracy,
    double averageResponseTime
) {
}
