package com.Project.quizLive.dto;

import java.time.LocalDateTime;
import java.util.UUID;

/** QUIZ_PAUSED or QUIZ_RESUMED, with the time left on the current question. */
public record SessionTimerEvent(
    String eventType,
    UUID sessionId,
    LocalDateTime at,
    long remainingMs
) {
}
