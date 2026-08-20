package com.Project.quizLive.exception;

import org.springframework.http.HttpStatus;

public class InvalidAnswerException extends QuizLiveException {
    public InvalidAnswerException(String message) {
        super(HttpStatus.UNPROCESSABLE_ENTITY, "INVALID_ANSWER", message);
    }
}
