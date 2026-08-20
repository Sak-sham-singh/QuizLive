package com.Project.quizLive.exception;

import org.springframework.http.HttpStatus;

public class QuestionNotFoundException extends QuizLiveException {
    public QuestionNotFoundException(String message) {
        super(HttpStatus.NOT_FOUND, "QUESTION_NOT_FOUND", message);
    }
}
