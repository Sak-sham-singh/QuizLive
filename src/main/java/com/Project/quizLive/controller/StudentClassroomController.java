package com.Project.quizLive.controller;

import com.Project.quizLive.dto.ClassroomResponse;
import com.Project.quizLive.dto.ClassroomStudentResponse;
import com.Project.quizLive.service.ClassroomService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/student/classrooms")
@RequiredArgsConstructor
@Tag(name = "Student")
public class StudentClassroomController {

    private final ClassroomService classroomService;

    @PostMapping("/{classroomId}/join")
    @Operation(summary = "Join classroom")
    public ClassroomStudentResponse join(@PathVariable UUID classroomId) {
        return classroomService.joinClassroom(classroomId);
    }

    @GetMapping
    @Operation(summary = "List joined classrooms")
    public List<ClassroomResponse> list() {
        return classroomService.listStudentClassrooms();
    }
}
