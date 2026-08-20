package com.Project.quizLive.dto;

import java.time.LocalDateTime;
import java.util.UUID;

public record ClassroomResponse(
    UUID id,
    String name,
    String description,
    UUID teacherId,
    String teacherName,
    LocalDateTime createdAt
) {
}
