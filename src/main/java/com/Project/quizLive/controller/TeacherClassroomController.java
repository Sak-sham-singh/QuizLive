package com.Project.quizLive.controller;

import com.Project.quizLive.dto.ClassroomRequest;
import com.Project.quizLive.dto.ClassroomResponse;
import com.Project.quizLive.service.ClassroomService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/teacher/classrooms")
@RequiredArgsConstructor
@Tag(name = "Teacher")
public class TeacherClassroomController {

    private final ClassroomService classroomService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create classroom")
    public ClassroomResponse create(@Valid @RequestBody ClassroomRequest request) {
        return classroomService.createClassroom(request);
    }

    @GetMapping
    @Operation(summary = "List teacher classrooms")
    public List<ClassroomResponse> list() {
        return classroomService.listTeacherClassrooms();
    }
}
