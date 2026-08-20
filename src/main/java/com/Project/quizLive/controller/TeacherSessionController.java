package com.Project.quizLive.controller;

import com.Project.quizLive.dto.QuizSessionResponse;
import com.Project.quizLive.dto.TeacherSessionResultsResponse;
import com.Project.quizLive.service.AnswerService;
import com.Project.quizLive.service.QuizSessionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@Tag(name = "Teacher")
public class TeacherSessionController {

    private final QuizSessionService quizSessionService;
    private final AnswerService answerService;

    @PostMapping("/api/teacher/quizzes/{quizId}/sessions")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create quiz session")
    public QuizSessionResponse createSession(@PathVariable UUID quizId) {
        return quizSessionService.createSession(quizId);
    }

    @PostMapping("/api/teacher/sessions/{sessionId}/start")
    public QuizSessionResponse start(@PathVariable UUID sessionId) {
        return quizSessionService.start(sessionId);
    }

    @PostMapping("/api/teacher/sessions/{sessionId}/pause")
    public QuizSessionResponse pause(@PathVariable UUID sessionId) {
        return quizSessionService.pause(sessionId);
    }

    @PostMapping("/api/teacher/sessions/{sessionId}/resume")
    public QuizSessionResponse resume(@PathVariable UUID sessionId) {
        return quizSessionService.resume(sessionId);
    }

    @PostMapping("/api/teacher/sessions/{sessionId}/next")
    public QuizSessionResponse next(@PathVariable UUID sessionId) {
        return quizSessionService.next(sessionId);
    }

    @PostMapping("/api/teacher/sessions/{sessionId}/end")
    public QuizSessionResponse end(@PathVariable UUID sessionId) {
        return quizSessionService.end(sessionId);
    }

    @GetMapping("/api/teacher/sessions/{sessionId}/results")
    public TeacherSessionResultsResponse results(@PathVariable UUID sessionId) {
        return answerService.teacherResults(sessionId);
    }
}
