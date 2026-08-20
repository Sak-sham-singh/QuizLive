package com.Project.quizLive.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.Project.quizLive.dto.ClassroomRequest;
import com.Project.quizLive.entity.Classroom;
import com.Project.quizLive.entity.Role;
import com.Project.quizLive.entity.User;
import com.Project.quizLive.exception.DuplicateResourceException;
import com.Project.quizLive.repository.ClassroomRepository;
import com.Project.quizLive.repository.ClassroomStudentRepository;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ClassroomServiceTest {

    @Mock
    private ClassroomRepository classroomRepository;

    @Mock
    private ClassroomStudentRepository classroomStudentRepository;

    @Mock
    private CurrentUserService currentUserService;

    @Mock
    private ResponseMapper responseMapper;

    private ClassroomService classroomService;

    @BeforeEach
    void setUp() {
        classroomService = new ClassroomService(
            classroomRepository,
            classroomStudentRepository,
            currentUserService,
            responseMapper
        );
    }

    @Test
    void duplicateMembershipShouldThrowConflict() {
        User student = User.builder().id(UUID.randomUUID()).name("S").role(Role.STUDENT).build();
        Classroom classroom = Classroom.builder().id(UUID.randomUUID()).name("C").build();
        when(currentUserService.currentUser(Role.STUDENT)).thenReturn(student);
        when(classroomRepository.findById(classroom.getId())).thenReturn(java.util.Optional.of(classroom));
        when(classroomStudentRepository.existsByClassroomAndStudent(classroom, student)).thenReturn(true);

        assertThatThrownBy(() -> classroomService.joinClassroom(classroom.getId())).isInstanceOf(
            DuplicateResourceException.class
        );
    }
}
