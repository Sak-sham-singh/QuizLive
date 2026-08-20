package com.Project.quizLive.dto;

import com.Project.quizLive.entity.Difficulty;
import com.Project.quizLive.entity.Option;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record QuestionRequest(
    @NotBlank @Size(max = 3000) String text,
    @NotBlank @Size(max = 1000) String optionA,
    @NotBlank @Size(max = 1000) String optionB,
    @NotBlank @Size(max = 1000) String optionC,
    @NotBlank @Size(max = 1000) String optionD,
    @NotNull Option correctOption,
    @NotBlank @Size(max = 120) String subject,
    @NotBlank @Size(max = 120) String topic,
    @NotNull Difficulty difficulty
) {
}
