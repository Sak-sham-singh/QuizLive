package com.Project.quizLive.service;

import com.Project.quizLive.dto.ClassroomRequest;
import com.Project.quizLive.dto.ClassroomResponse;
import com.Project.quizLive.dto.ClassroomStudentResponse;
import com.Project.quizLive.entity.Classroom;
import com.Project.quizLive.entity.ClassroomStudent;
import com.Project.quizLive.entity.Role;
import com.Project.quizLive.entity.User;
import com.Project.quizLive.exception.ClassroomNotFoundException;
import com.Project.quizLive.exception.DuplicateResourceException;
import com.Project.quizLive.repository.ClassroomRepository;
import com.Project.quizLive.repository.ClassroomStudentRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ClassroomService {

    private final ClassroomRepository classroomRepository;
    private final ClassroomStudentRepository classroomStudentRepository;
    private final CurrentUserService currentUserService;
    private final ResponseMapper responseMapper;

    @Transactional
    public ClassroomResponse createClassroom(ClassroomRequest request) {
        User teacher = currentUserService.currentUser(Role.TEACHER);
        Classroom classroom = classroomRepository.save(
            Classroom.builder().name(request.name()).description(request.description()).teacher(teacher).build()
        );
        return responseMapper.toClassroomResponse(classroom);
    }

    public List<ClassroomResponse> listTeacherClassrooms() {
        User teacher = currentUserService.currentUser(Role.TEACHER);
        return classroomRepository.findByTeacher(teacher).stream().map(responseMapper::toClassroomResponse).toList();
    }

    @Transactional
    public ClassroomStudentResponse joinClassroom(UUID classroomId) {
        User student = currentUserService.currentUser(Role.STUDENT);
        Classroom classroom = classroomRepository
            .findById(classroomId)
            .orElseThrow(() -> new ClassroomNotFoundException("Classroom not found"));
        if (classroomStudentRepository.existsByClassroomAndStudent(classroom, student)) {
            throw new DuplicateResourceException("Student already joined this classroom");
        }
        try {
            ClassroomStudent membership = classroomStudentRepository.save(
                ClassroomStudent.builder().classroom(classroom).student(student).build()
            );
            return new ClassroomStudentResponse(
                classroom.getId(),
                classroom.getName(),
                student.getId(),
                student.getName(),
                membership.getJoinedAt()
            );
        } catch (DataIntegrityViolationException ex) {
            throw new DuplicateResourceException("Student already joined this classroom");
        }
    }

    public List<ClassroomResponse> listStudentClassrooms() {
        User student = currentUserService.currentUser(Role.STUDENT);
        return classroomStudentRepository
            .findByStudent(student)
            .stream()
            .map(ClassroomStudent::getClassroom)
            .map(responseMapper::toClassroomResponse)
            .toList();
    }
}
