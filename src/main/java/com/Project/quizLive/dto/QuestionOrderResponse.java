package com.Project.quizLive.dto;

import java.util.UUID;

public record QuestionOrderResponse(
    UUID questionId,
    Integer questionOrder,
    String text
) {
}
