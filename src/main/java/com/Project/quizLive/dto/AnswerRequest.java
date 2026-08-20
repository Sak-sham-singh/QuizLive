package com.Project.quizLive.dto;

import com.Project.quizLive.entity.Option;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record AnswerRequest(
    @NotNull UUID questionId,
    @NotNull Option selectedOption
) {
}
