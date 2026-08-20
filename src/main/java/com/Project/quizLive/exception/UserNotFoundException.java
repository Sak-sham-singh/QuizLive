package com.Project.quizLive.exception;

import org.springframework.http.HttpStatus;

public class UserNotFoundException extends QuizLiveException {
    public UserNotFoundException(String message) {
        super(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", message);
    }
}
