package com.Project.quizLive.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

public record QuizRequest(
    @NotBlank @Size(max = 160) String title,
    @Size(max = 1000) String description,
    @NotNull UUID classroomId,
    @NotNull @Min(5) @Max(300) Integer timePerQuestion,
    @NotEmpty List<UUID> questionIds
) {
}
