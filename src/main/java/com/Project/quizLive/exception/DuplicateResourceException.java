package com.Project.quizLive.exception;

import org.springframework.http.HttpStatus;

public class DuplicateResourceException extends QuizLiveException {
    public DuplicateResourceException(String message) {
        super(HttpStatus.CONFLICT, "DUPLICATE_RESOURCE", message);
    }
}
