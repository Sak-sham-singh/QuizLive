package com.Project.quizLive.exception;

import org.springframework.http.HttpStatus;

public class QuizNotFoundException extends QuizLiveException {
    public QuizNotFoundException(String message) {
        super(HttpStatus.NOT_FOUND, "QUIZ_NOT_FOUND", message);
    }
}
