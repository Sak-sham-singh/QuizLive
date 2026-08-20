package com.Project.quizLive.controller;

import com.Project.quizLive.dto.CreateTeacherRequest;
import com.Project.quizLive.dto.UserResponse;
import com.Project.quizLive.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@Tag(name = "Admin")
public class AdminController {

    private final AuthService authService;

    @PostMapping("/teachers")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create teacher account (ADMIN only)")
    public UserResponse createTeacher(@Valid @RequestBody CreateTeacherRequest request) {
        return authService.createTeacher(request);
    }
}
