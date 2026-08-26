package com.Project.quizLive.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.Project.quizLive.dto.AnswerRequest;
import com.Project.quizLive.entity.Classroom;
import com.Project.quizLive.entity.ClassroomStudent;
import com.Project.quizLive.entity.Option;
import com.Project.quizLive.entity.Question;
import com.Project.quizLive.entity.Quiz;
import com.Project.quizLive.entity.QuizSession;
import com.Project.quizLive.entity.Role;
import com.Project.quizLive.entity.SessionStatus;
import com.Project.quizLive.entity.User;
import com.Project.quizLive.exception.InvalidAnswerException;
import com.Project.quizLive.repository.ClassroomStudentRepository;
import com.Project.quizLive.repository.StudentAnswerRepository;
import jakarta.persistence.EntityManager;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessagingTemplate;

@ExtendWith(MockitoExtension.class)
class AnswerServiceTest {

    @Mock
    private CurrentUserService currentUserService;

    @Mock
    private QuizSessionService quizSessionService;

    @Mock
    private StudentAnswerRepository studentAnswerRepository;

    @Mock
    private ClassroomStudentRepository classroomStudentRepository;

    @Mock
    private LeaderboardService leaderboardService;

    @Mock
    private SimpMessagingTemplate messagingTemplate;

    @Mock
    private EntityManager entityManager;

    private AnswerService answerService;

    @BeforeEach
    void setUp() {
        answerService = new AnswerService(
            currentUserService,
            quizSessionService,
            studentAnswerRepository,
            classroomStudentRepository,
            leaderboardService,
            messagingTemplate,
            entityManager
        );
    }

    @Test
    void lateAnswerShouldBeRejected() {
        User student = User.builder().id(UUID.randomUUID()).role(Role.STUDENT).build();
        Classroom classroom = Classroom.builder().id(UUID.randomUUID()).build();
        Quiz quiz = Quiz.builder().id(UUID.randomUUID()).classroom(classroom).timePerQuestion(10).build();
        QuizSession session = QuizSession
            .builder()
            .id(UUID.randomUUID())
            .quiz(quiz)
            .status(SessionStatus.LIVE)
            .currentQuestionStartedAt(LocalDateTime.now().minusSeconds(30))
            .build();
        Question currentQuestion = Question.builder().id(UUID.randomUUID()).correctOption(Option.A).build();
        when(currentUserService.currentUser(Role.STUDENT)).thenReturn(student);
        when(quizSessionService.getById(session.getId())).thenReturn(session);
        when(classroomStudentRepository.findByClassroomAndStudent(classroom, student)).thenReturn(
            Optional.of(ClassroomStudent.builder().classroom(classroom).student(student).build())
        );
        when(quizSessionService.getCurrentQuestion(session)).thenReturn(currentQuestion);

        assertThatThrownBy(() ->
            answerService.submit(session.getId(), new AnswerRequest(currentQuestion.getId(), Option.A))
        ).isInstanceOf(InvalidAnswerException.class);
    }
}
