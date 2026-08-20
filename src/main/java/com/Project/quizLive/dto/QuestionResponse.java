package com.Project.quizLive.dto;

import com.Project.quizLive.entity.Difficulty;
import com.Project.quizLive.entity.Option;
import java.util.UUID;

public record QuestionResponse(
    UUID id,
    String text,
    String optionA,
    String optionB,
    String optionC,
    String optionD,
    Option correctOption,
    String subject,
    String topic,
    Difficulty difficulty,
    UUID createdById
) {
}
