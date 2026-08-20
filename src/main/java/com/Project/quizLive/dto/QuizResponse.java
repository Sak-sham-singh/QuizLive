package com.Project.quizLive.dto;

import com.Project.quizLive.entity.QuizStatus;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record QuizResponse(
    UUID id,
    String title,
    String description,
    UUID classroomId,
    String classroomName,
    Integer timePerQuestion,
    QuizStatus status,
    LocalDateTime createdAt,
    List<QuestionOrderResponse> questions
) {
}
