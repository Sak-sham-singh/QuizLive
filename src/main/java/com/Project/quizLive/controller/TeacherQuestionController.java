package com.Project.quizLive.controller;

import com.Project.quizLive.dto.QuestionRequest;
import com.Project.quizLive.dto.QuestionResponse;
import com.Project.quizLive.service.QuestionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/teacher/questions")
@RequiredArgsConstructor
@Tag(name = "Teacher")
public class TeacherQuestionController {

    private final QuestionService questionService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create question")
    public QuestionResponse create(@Valid @RequestBody QuestionRequest request) {
        return questionService.create(request);
    }

    @GetMapping
    @Operation(summary = "List teacher questions")
    public List<QuestionResponse> list() {
        return questionService.list();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get question by id")
    public QuestionResponse get(@PathVariable UUID id) {
        return questionService.get(id);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update question")
    public QuestionResponse update(@PathVariable UUID id, @Valid @RequestBody QuestionRequest request) {
        return questionService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete question")
    public void delete(@PathVariable UUID id) {
        questionService.delete(id);
    }
}
