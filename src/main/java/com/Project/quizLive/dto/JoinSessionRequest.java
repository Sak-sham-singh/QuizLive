package com.Project.quizLive.dto;

import jakarta.validation.constraints.NotBlank;

public record JoinSessionRequest(@NotBlank String joinCode) {
}
