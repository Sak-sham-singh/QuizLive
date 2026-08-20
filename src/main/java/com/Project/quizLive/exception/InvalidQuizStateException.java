package com.Project.quizLive.exception;

import org.springframework.http.HttpStatus;

public class InvalidQuizStateException extends QuizLiveException {
    public InvalidQuizStateException(String message) {
        super(HttpStatus.UNPROCESSABLE_ENTITY, "INVALID_QUIZ_STATE", message);
    }
}
