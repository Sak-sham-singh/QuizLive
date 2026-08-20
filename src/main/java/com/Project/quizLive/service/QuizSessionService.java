package com.Project.quizLive.service;

import com.Project.quizLive.dto.JoinSessionRequest;
import com.Project.quizLive.dto.QuestionEndedEvent;
import com.Project.quizLive.dto.QuestionStartedEvent;
import com.Project.quizLive.dto.QuizCompletedEvent;
import com.Project.quizLive.dto.QuizSessionResponse;
import com.Project.quizLive.dto.QuizStartedEvent;
import com.Project.quizLive.dto.StudentJoinedEvent;
import com.Project.quizLive.entity.Classroom;
import com.Project.quizLive.entity.ClassroomStudent;
import com.Project.quizLive.entity.Question;
import com.Project.quizLive.entity.Quiz;
import com.Project.quizLive.entity.QuizQuestion;
import com.Project.quizLive.entity.QuizSession;
import com.Project.quizLive.entity.Role;
import com.Project.quizLive.entity.SessionStatus;
import com.Project.quizLive.entity.User;
import com.Project.quizLive.exception.InvalidQuizStateException;
import com.Project.quizLive.exception.QuizNotFoundException;
import com.Project.quizLive.exception.QuizSessionNotFoundException;
import com.Project.quizLive.repository.ClassroomStudentRepository;
import com.Project.quizLive.repository.QuizQuestionRepository;
import com.Project.quizLive.repository.QuizRepository;
import com.Project.quizLive.repository.QuizSessionRepository;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class QuizSessionService {

    private static final String CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int CODE_LENGTH = 6;

    private final QuizRepository quizRepository;
    private final QuizQuestionRepository quizQuestionRepository;
    private final QuizSessionRepository quizSessionRepository;
    private final ClassroomStudentRepository classroomStudentRepository;
    private final CurrentUserService currentUserService;
    private final LeaderboardService leaderboardService;
    private final SimpMessagingTemplate messagingTemplate;
    private final SecureRandom secureRandom = new SecureRandom();

    @Transactional
    public QuizSessionResponse createSession(UUID quizId) {
        User teacher = currentUserService.currentUser(Role.TEACHER);
        Quiz quiz = quizRepository
            .findByIdAndTeacher(quizId, teacher)
            .orElseThrow(() -> new QuizNotFoundException("Quiz not found"));
        QuizSession session = quizSessionRepository.save(
            QuizSession
                .builder()
                .quiz(quiz)
                .joinCode(generateJoinCode())
                .status(SessionStatus.WAITING)
                .currentQuestionIndex(0)
                .build()
        );
        return toResponse(session);
    }

    @Transactional
    public QuizSessionResponse start(UUID sessionId) {
        QuizSession session = ownedSession(sessionId);
        if (session.getStatus() != SessionStatus.WAITING) {
            throw new InvalidQuizStateException("Only WAITING session can be started");
        }
        session.setStatus(SessionStatus.LIVE);
        session.setStartedAt(LocalDateTime.now());
        session.setCurrentQuestionIndex(0);
        session.setCurrentQuestionStartedAt(LocalDateTime.now());
        quizSessionRepository.save(session);
        publish("/state", new QuizStartedEvent("QUIZ_STARTED", session.getId(), session.getStartedAt()), session.getId());
        publishQuestionStarted(session);
        return toResponse(session);
    }

    @Transactional
    public QuizSessionResponse pause(UUID sessionId) {
        QuizSession session = ownedSession(sessionId);
        if (session.getStatus() != SessionStatus.LIVE) {
            throw new InvalidQuizStateException("Only LIVE session can be paused");
        }
        session.setStatus(SessionStatus.PAUSED);
        quizSessionRepository.save(session);
        return toResponse(session);
    }

    @Transactional
    public QuizSessionResponse resume(UUID sessionId) {
        QuizSession session = ownedSession(sessionId);
        if (session.getStatus() != SessionStatus.PAUSED) {
            throw new InvalidQuizStateException("Only PAUSED session can be resumed");
        }
        session.setStatus(SessionStatus.LIVE);
        session.setCurrentQuestionStartedAt(LocalDateTime.now());
        quizSessionRepository.save(session);
        publishQuestionStarted(session);
        return toResponse(session);
    }

    @Transactional
    public QuizSessionResponse next(UUID sessionId) {
        QuizSession session = ownedSession(sessionId);
        if (session.getStatus() != SessionStatus.LIVE) {
            throw new InvalidQuizStateException("Only LIVE session can move to next question");
        }
        Question currentQuestion = getCurrentQuestion(session);
        publish("/state", new QuestionEndedEvent("QUESTION_ENDED", session.getId(), currentQuestion.getId(), LocalDateTime.now()), session.getId());

        int nextIndex = session.getCurrentQuestionIndex() + 1;
        int total = quizQuestionRepository.findByQuizOrderByQuestionOrderAsc(session.getQuiz()).size();
        if (nextIndex >= total) {
            session.setStatus(SessionStatus.COMPLETED);
            session.setEndedAt(LocalDateTime.now());
            quizSessionRepository.save(session);
            publish(
                "/state",
                new QuizCompletedEvent("QUIZ_COMPLETED", session.getId(), session.getEndedAt(), leaderboardService.buildLeaderboard(session)),
                session.getId()
            );
            return toResponse(session);
        }
        session.setCurrentQuestionIndex(nextIndex);
        session.setCurrentQuestionStartedAt(LocalDateTime.now());
        quizSessionRepository.save(session);
        publishQuestionStarted(session);
        return toResponse(session);
    }

    @Transactional
    public QuizSessionResponse end(UUID sessionId) {
        QuizSession session = ownedSession(sessionId);
        if (session.getStatus() != SessionStatus.LIVE && session.getStatus() != SessionStatus.PAUSED) {
            throw new InvalidQuizStateException("Only LIVE or PAUSED sessions can be ended");
        }
        session.setStatus(SessionStatus.COMPLETED);
        session.setEndedAt(LocalDateTime.now());
        quizSessionRepository.save(session);
        publish(
            "/state",
            new QuizCompletedEvent("QUIZ_COMPLETED", session.getId(), session.getEndedAt(), leaderboardService.buildLeaderboard(session)),
            session.getId()
        );
        return toResponse(session);
    }

    @Transactional
    public QuizSessionResponse join(JoinSessionRequest request) {
        User student = currentUserService.currentUser(Role.STUDENT);
        QuizSession session = quizSessionRepository
            .findByJoinCode(request.joinCode().trim().toUpperCase())
            .orElseThrow(() -> new QuizSessionNotFoundException("Session not found"));
        Classroom classroom = session.getQuiz().getClassroom();
        ClassroomStudent membership = classroomStudentRepository
            .findByClassroomAndStudent(classroom, student)
            .orElseThrow(() -> new InvalidQuizStateException("Student is not enrolled in the session classroom"));
        publish(
            "/state",
            new StudentJoinedEvent("STUDENT_JOINED", session.getId(), student.getId(), student.getName(), membership.getJoinedAt()),
            session.getId()
        );
        return toResponse(session);
    }

    public QuizSessionResponse studentSession(UUID sessionId) {
        User student = currentUserService.currentUser(Role.STUDENT);
        QuizSession session = quizSessionRepository
            .findById(sessionId)
            .orElseThrow(() -> new QuizSessionNotFoundException("Session not found"));
        classroomStudentRepository
            .findByClassroomAndStudent(session.getQuiz().getClassroom(), student)
            .orElseThrow(() -> new InvalidQuizStateException("Student is not enrolled in the session classroom"));
        return toResponse(session);
    }

    public QuizSession getById(UUID sessionId) {
        return quizSessionRepository.findById(sessionId).orElseThrow(() -> new QuizSessionNotFoundException("Session not found"));
    }

    public QuizSession ownedSession(UUID sessionId) {
        User teacher = currentUserService.currentUser(Role.TEACHER);
        return quizSessionRepository
            .findByIdAndQuiz_Teacher(sessionId, teacher)
            .orElseThrow(() -> new QuizSessionNotFoundException("Session not found"));
    }

    public Question getCurrentQuestion(QuizSession session) {
        List<QuizQuestion> questions = quizQuestionRepository.findByQuizOrderByQuestionOrderAsc(session.getQuiz());
        if (session.getCurrentQuestionIndex() < 0 || session.getCurrentQuestionIndex() >= questions.size()) {
            throw new InvalidQuizStateException("Current question index is invalid");
        }
        return questions.get(session.getCurrentQuestionIndex()).getQuestion();
    }

    public int questionCount(QuizSession session) {
        return quizQuestionRepository.findByQuizOrderByQuestionOrderAsc(session.getQuiz()).size();
    }

    private String generateJoinCode() {
        String code;
        do {
            StringBuilder sb = new StringBuilder(CODE_LENGTH);
            for (int i = 0; i < CODE_LENGTH; i++) {
                sb.append(CODE_CHARS.charAt(secureRandom.nextInt(CODE_CHARS.length())));
            }
            code = sb.toString();
        } while (quizSessionRepository.existsByJoinCode(code));
        return code;
    }

    private void publishQuestionStarted(QuizSession session) {
        Question question = getCurrentQuestion(session);
        LocalDateTime startedAt = session.getCurrentQuestionStartedAt();
        LocalDateTime deadline = startedAt.plusSeconds(session.getQuiz().getTimePerQuestion());
        QuestionStartedEvent event = new QuestionStartedEvent(
            "QUESTION_STARTED",
            session.getId(),
            session.getCurrentQuestionIndex() + 1,
            questionCount(session),
            question.getId(),
            question.getText(),
            Map.of("A", question.getOptionA(), "B", question.getOptionB(), "C", question.getOptionC(), "D", question.getOptionD()),
            startedAt,
            deadline
        );
        publish("/questions", event, session.getId());
    }

    private void publish(String suffix, Object payload, UUID sessionId) {
        messagingTemplate.convertAndSend("/topic/sessions/" + sessionId + suffix, payload);
    }

    private QuizSessionResponse toResponse(QuizSession session) {
        return new QuizSessionResponse(
            session.getId(),
            session.getQuiz().getId(),
            session.getQuiz().getTitle(),
            session.getJoinCode(),
            session.getStatus(),
            session.getCurrentQuestionIndex(),
            questionCount(session),
            session.getStartedAt(),
            session.getEndedAt()
        );
    }
}
