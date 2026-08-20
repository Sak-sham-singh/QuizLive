package com.Project.quizLive.dto;

public record AuthResponse(
    String token,
    UserResponse user
) {
}
