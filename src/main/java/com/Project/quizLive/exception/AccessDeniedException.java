package com.Project.quizLive.exception;

import org.springframework.http.HttpStatus;

public class AccessDeniedException extends QuizLiveException {
    public AccessDeniedException(String message) {
        super(HttpStatus.FORBIDDEN, "ACCESS_DENIED", message);
    }
}
