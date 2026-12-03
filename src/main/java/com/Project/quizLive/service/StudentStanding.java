package com.Project.quizLive.service;

import java.util.UUID;

/** One student's position in a session, with the totals behind it. */
public record StudentStanding(
    int rank,
    UUID studentId,
    String studentName,
    int score,
    int correctAnswers,
    int answeredQuestions,
    double averageResponseTimeMs
) {
}
