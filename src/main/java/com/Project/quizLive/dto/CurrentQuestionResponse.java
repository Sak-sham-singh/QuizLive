package com.Project.quizLive.dto;

import com.Project.quizLive.entity.Option;
import com.Project.quizLive.entity.SessionStatus;
import java.util.Map;
import java.util.UUID;

/**
 * The question on screen right now, for clients that (re)load mid-session.
 * For students, selectedOption is their answer to this question if they already gave one.
 */
public record CurrentQuestionResponse(
    UUID sessionId,
    SessionStatus status,
    int questionNumber,
    int totalQuestions,
    UUID questionId,
    String questionText,
    Map<String, String> options,
    int timeLimitSeconds,
    long remainingMs,
    Option selectedOption
) {
}
