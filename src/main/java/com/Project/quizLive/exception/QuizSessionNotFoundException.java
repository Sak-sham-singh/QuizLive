package com.Project.quizLive.exception;

import org.springframework.http.HttpStatus;

public class QuizSessionNotFoundException extends QuizLiveException {
    public QuizSessionNotFoundException(String message) {
        super(HttpStatus.NOT_FOUND, "QUIZ_SESSION_NOT_FOUND", message);
    }
}
