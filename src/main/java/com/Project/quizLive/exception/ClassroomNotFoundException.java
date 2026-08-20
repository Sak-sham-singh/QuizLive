package com.Project.quizLive.exception;

import org.springframework.http.HttpStatus;

public class ClassroomNotFoundException extends QuizLiveException {
    public ClassroomNotFoundException(String message) {
        super(HttpStatus.NOT_FOUND, "CLASSROOM_NOT_FOUND", message);
    }
}
