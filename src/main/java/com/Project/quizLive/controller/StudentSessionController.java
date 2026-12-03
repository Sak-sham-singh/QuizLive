package com.Project.quizLive.controller;

import com.Project.quizLive.dto.AnswerRequest;
import com.Project.quizLive.dto.AnswerResponse;
import com.Project.quizLive.dto.CurrentQuestionResponse;
import com.Project.quizLive.dto.JoinSessionRequest;
import com.Project.quizLive.dto.QuizResultResponse;
import com.Project.quizLive.dto.QuizSessionResponse;
import com.Project.quizLive.service.AnswerService;
import com.Project.quizLive.service.QuizSessionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/student/sessions")
@RequiredArgsConstructor
@Tag(name = "Student")
public class StudentSessionController {

    private final QuizSessionService quizSessionService;
    private final AnswerService answerService;

    @PostMapping("/join")
    @Operation(summary = "Join live session by join code")
    public QuizSessionResponse join(@Valid @RequestBody JoinSessionRequest request) {
        return quizSessionService.join(request);
    }

    @GetMapping("/{sessionId}")
    @Operation(summary = "Get session details for student")
    public QuizSessionResponse session(@PathVariable UUID sessionId) {
        return quizSessionService.studentSession(sessionId);
    }

    @GetMapping("/{sessionId}/current-question")
    @Operation(summary = "Current question, with the student's answer if given (204 when none)")
    public ResponseEntity<CurrentQuestionResponse> currentQuestion(@PathVariable UUID sessionId) {
        return quizSessionService
            .studentCurrentQuestion(sessionId)
            .map(ResponseEntity::ok)
            .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @PostMapping("/{sessionId}/answers")
    @Operation(summary = "Submit answer for active question")
    public AnswerResponse answer(@PathVariable UUID sessionId, @Valid @RequestBody AnswerRequest request) {
        return answerService.submit(sessionId, request);
    }

    @GetMapping("/{sessionId}/result")
    @Operation(summary = "Get student's session result")
    public QuizResultResponse result(@PathVariable UUID sessionId) {
        return answerService.studentResult(sessionId);
    }
}
