package com.Project.quizLive.repository;

import java.util.UUID;

/** Per-student answer totals for one session, computed in the database. */
public record StudentScore(
    UUID studentId,
    String studentName,
    Long correctCount,
    Long answeredCount,
    Double avgResponseTimeMs
) {
}
