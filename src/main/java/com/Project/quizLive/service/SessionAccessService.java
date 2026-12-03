package com.Project.quizLive.service;

import com.Project.quizLive.entity.QuizSession;
import com.Project.quizLive.entity.User;
import com.Project.quizLive.repository.ClassroomStudentRepository;
import com.Project.quizLive.repository.QuizSessionRepository;
import com.Project.quizLive.repository.UserRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Decides who may see a session's live data: its teacher, students of its classroom, and admins. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SessionAccessService {

    private final QuizSessionRepository quizSessionRepository;
    private final ClassroomStudentRepository classroomStudentRepository;
    private final UserRepository userRepository;

    public boolean canView(QuizSession session, User user) {
        return switch (user.getRole()) {
            case ADMIN -> true;
            case TEACHER -> session.getQuiz().getTeacher().getId().equals(user.getId());
            case STUDENT -> classroomStudentRepository.existsByClassroom_IdAndStudent_Id(
                session.getQuiz().getClassroom().getId(),
                user.getId()
            );
        };
    }

    public boolean canView(UUID sessionId, String email) {
        return userRepository
            .findByEmail(AuthService.normalizeEmail(email))
            .flatMap(user -> quizSessionRepository.findById(sessionId).map(session -> canView(session, user)))
            .orElse(false);
    }
}
