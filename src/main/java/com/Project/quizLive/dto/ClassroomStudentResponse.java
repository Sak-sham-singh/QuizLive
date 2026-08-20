package com.Project.quizLive.dto;

import java.time.LocalDateTime;
import java.util.UUID;

public record ClassroomStudentResponse(
    UUID classroomId,
    String classroomName,
    UUID studentId,
    String studentName,
    LocalDateTime joinedAt
) {
}
