package com.Project.quizLive.controller;

import com.Project.quizLive.dto.QuizRequest;
import com.Project.quizLive.dto.QuizResponse;
import com.Project.quizLive.service.QuizService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/teacher/quizzes")
@RequiredArgsConstructor
@Tag(name = "Teacher")
public class TeacherQuizController {

    private final QuizService quizService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create quiz")
    public QuizResponse create(@Valid @RequestBody QuizRequest request) {
        return quizService.create(request);
    }

    @GetMapping
    @Operation(summary = "List quizzes")
    public List<QuizResponse> list() {
        return quizService.list();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get quiz")
    public QuizResponse get(@PathVariable UUID id) {
        return quizService.get(id);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update quiz")
    public QuizResponse update(@PathVariable UUID id, @Valid @RequestBody QuizRequest request) {
        return quizService.update(id, request);
    }
}
