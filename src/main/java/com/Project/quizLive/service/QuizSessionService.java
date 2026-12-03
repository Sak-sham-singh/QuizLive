package com.Project.quizLive.service;

import com.Project.quizLive.dto.CurrentQuestionResponse;
import com.Project.quizLive.dto.JoinSessionRequest;
import com.Project.quizLive.dto.QuestionEndedEvent;
import com.Project.quizLive.dto.QuestionStartedEvent;
import com.Project.quizLive.dto.QuizCompletedEvent;
import com.Project.quizLive.dto.QuizSessionResponse;
import com.Project.quizLive.dto.QuizStartedEvent;
import com.Project.quizLive.dto.SessionTimerEvent;
import com.Project.quizLive.dto.StudentJoinedEvent;
import com.Project.quizLive.entity.Classroom;
import com.Project.quizLive.entity.Option;
import com.Project.quizLive.entity.Question;
import com.Project.quizLive.entity.Quiz;
import com.Project.quizLive.entity.QuizSession;
import com.Project.quizLive.entity.QuizStatus;
import com.Project.quizLive.entity.Role;
import com.Project.quizLive.entity.SessionParticipant;
import com.Project.quizLive.entity.SessionStatus;
import com.Project.quizLive.entity.StudentAnswer;
import com.Project.quizLive.entity.User;
import com.Project.quizLive.exception.InvalidQuizStateException;
import com.Project.quizLive.exception.QuizNotFoundException;
import com.Project.quizLive.exception.QuizSessionNotFoundException;
import com.Project.quizLive.repository.ClassroomStudentRepository;
import com.Project.quizLive.repository.QuizQuestionRepository;
import com.Project.quizLive.repository.QuizRepository;
import com.Project.quizLive.repository.QuizSessionRepository;
import com.Project.quizLive.repository.SessionParticipantRepository;
import com.Project.quizLive.repository.StudentAnswerRepository;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class QuizSessionService {

    private static final String CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int CODE_LENGTH = 6;

    private final QuizRepository quizRepository;
    private final QuizQuestionRepository quizQuestionRepository;
    private final QuizSessionRepository quizSessionRepository;
    private final ClassroomStudentRepository classroomStudentRepository;
    private final SessionParticipantRepository sessionParticipantRepository;
    private final StudentAnswerRepository studentAnswerRepository;
    private final CurrentUserService currentUserService;
    private final LeaderboardService leaderboardService;
    private final SessionEventPublisher eventPublisher;
    private final SecureRandom secureRandom = new SecureRandom();

    @Transactional
    public QuizSessionResponse createSession(UUID quizId) {
        User teacher = currentUserService.currentUser(Role.TEACHER);
        Quiz quiz = quizRepository
            .findByIdAndTeacher(quizId, teacher)
            .orElseThrow(() -> new QuizNotFoundException("Quiz not found"));
        if (quiz.getStatus() != QuizStatus.READY) {
            throw new InvalidQuizStateException("Quiz has no questions and cannot be run");
        }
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
        LocalDateTime now = LocalDateTime.now();
        session.setStatus(SessionStatus.LIVE);
        session.setStartedAt(now);
        session.setCurrentQuestionIndex(0);
        session.setCurrentQuestionStartedAt(now);
        session.setPausedRemainingMs(null);
        quizSessionRepository.save(session);
        publish(session, "/state", new QuizStartedEvent("QUIZ_STARTED", session.getId(), session.getStartedAt()));
        publishQuestionStarted(session);
        return toResponse(session);
    }

    @Transactional
    public QuizSessionResponse pause(UUID sessionId) {
        QuizSession session = ownedSession(sessionId);
        if (session.getStatus() != SessionStatus.LIVE) {
            throw new InvalidQuizStateException("Only LIVE session can be paused");
        }
        LocalDateTime now = LocalDateTime.now();
        long remainingMs = Math.max(0, Duration.between(now, currentDeadline(session)).toMillis());
        session.setStatus(SessionStatus.PAUSED);
        session.setPausedRemainingMs(remainingMs);
        quizSessionRepository.save(session);
        publish(session, "/state", new SessionTimerEvent("QUIZ_PAUSED", session.getId(), now, remainingMs));
        return toResponse(session);
    }

    @Transactional
    public QuizSessionResponse resume(UUID sessionId) {
        QuizSession session = ownedSession(sessionId);
        if (session.getStatus() != SessionStatus.PAUSED) {
            throw new InvalidQuizStateException("Only PAUSED session can be resumed");
        }
        long totalMs = questionTimeMs(session);
        long remainingMs = session.getPausedRemainingMs() == null
            ? totalMs
            : Math.min(totalMs, session.getPausedRemainingMs());
        // Shift the start back by the time already used, so the deadline is now + remaining and
        // response times only count time the question was actually open.
        session.setCurrentQuestionStartedAt(LocalDateTime.now().minus(Duration.ofMillis(totalMs - remainingMs)));
        session.setStatus(SessionStatus.LIVE);
        session.setPausedRemainingMs(null);
        quizSessionRepository.save(session);
        publish(session, "/state", new SessionTimerEvent("QUIZ_RESUMED", session.getId(), LocalDateTime.now(), remainingMs));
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
        publish(session, "/state", new QuestionEndedEvent("QUESTION_ENDED", session.getId(), currentQuestion.getId(), LocalDateTime.now()));

        int nextIndex = session.getCurrentQuestionIndex() + 1;
        if (nextIndex >= questionCount(session)) {
            return complete(session);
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
        return complete(session);
    }

    @Transactional
    public QuizSessionResponse join(JoinSessionRequest request) {
        User student = currentUserService.currentUser(Role.STUDENT);
        QuizSession session = quizSessionRepository
            .findByJoinCode(request.joinCode().trim().toUpperCase())
            .orElseThrow(() -> new QuizSessionNotFoundException("Session not found"));
        if (session.getStatus() == SessionStatus.COMPLETED) {
            throw new InvalidQuizStateException("Session has already ended");
        }
        Classroom classroom = session.getQuiz().getClassroom();
        classroomStudentRepository
            .findByClassroomAndStudent(classroom, student)
            .orElseThrow(() -> new InvalidQuizStateException("Student is not enrolled in the session classroom"));

        Optional<SessionParticipant> existing = sessionParticipantRepository.findBySessionAndStudent(session, student);
        if (existing.isEmpty()) {
            SessionParticipant participant = sessionParticipantRepository.save(
                SessionParticipant.builder().session(session).student(student).build()
            );
            publish(
                session,
                "/state",
                new StudentJoinedEvent("STUDENT_JOINED", session.getId(), student.getId(), student.getName(), participant.getJoinedAt())
            );
        }
        return toResponse(session);
    }

    /** Records that a student took part, for students who answer without calling join first. */
    @Transactional
    public void ensureParticipant(QuizSession session, User student) {
        if (sessionParticipantRepository.findBySessionAndStudent(session, student).isEmpty()) {
            sessionParticipantRepository.save(SessionParticipant.builder().session(session).student(student).build());
        }
    }

    public QuizSessionResponse studentSession(UUID sessionId) {
        User student = currentUserService.currentUser(Role.STUDENT);
        QuizSession session = getById(sessionId);
        classroomStudentRepository
            .findByClassroomAndStudent(session.getQuiz().getClassroom(), student)
            .orElseThrow(() -> new InvalidQuizStateException("Student is not enrolled in the session classroom"));
        return toResponse(session);
    }

    public QuizSessionResponse teacherSession(UUID sessionId) {
        return toResponse(ownedSession(sessionId));
    }

    /** All sessions of one of the teacher's quizzes, running ones first, then newest first. */
    public List<QuizSessionResponse> quizSessions(UUID quizId) {
        User teacher = currentUserService.currentUser(Role.TEACHER);
        Quiz quiz = quizRepository
            .findByIdAndTeacher(quizId, teacher)
            .orElseThrow(() -> new QuizNotFoundException("Quiz not found"));
        return quizSessionRepository
            .findByQuiz(quiz)
            .stream()
            .sorted(
                Comparator
                    .comparing((QuizSession s) -> s.getStatus() == SessionStatus.COMPLETED)
                    .thenComparing(QuizSession::getStartedAt, Comparator.nullsFirst(Comparator.reverseOrder()))
            )
            .map(this::toResponse)
            .toList();
    }

    public Optional<CurrentQuestionResponse> teacherCurrentQuestion(UUID sessionId) {
        return currentQuestion(ownedSession(sessionId), null);
    }

    public Optional<CurrentQuestionResponse> studentCurrentQuestion(UUID sessionId) {
        User student = currentUserService.currentUser(Role.STUDENT);
        QuizSession session = getById(sessionId);
        classroomStudentRepository
            .findByClassroomAndStudent(session.getQuiz().getClassroom(), student)
            .orElseThrow(() -> new InvalidQuizStateException("Student is not enrolled in the session classroom"));
        return currentQuestion(session, student);
    }

    private Optional<CurrentQuestionResponse> currentQuestion(QuizSession session, User student) {
        if (session.getStatus() != SessionStatus.LIVE && session.getStatus() != SessionStatus.PAUSED) {
            return Optional.empty();
        }
        Question question = getCurrentQuestion(session);
        Option selected = student == null
            ? null
            : studentAnswerRepository
                .findBySessionAndStudentAndQuestion(session, student, question)
                .map(StudentAnswer::getSelectedOption)
                .orElse(null);
        return Optional.of(
            new CurrentQuestionResponse(
                session.getId(),
                session.getStatus(),
                session.getCurrentQuestionIndex() + 1,
                questionCount(session),
                question.getId(),
                question.getText(),
                options(question),
                session.getQuiz().getTimePerQuestion(),
                remainingMs(session),
                selected
            )
        );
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
        // Question orders are stored as 1..n, so the current index maps directly to an order.
        return quizQuestionRepository
            .findByQuizAndQuestionOrder(session.getQuiz(), session.getCurrentQuestionIndex() + 1)
            .orElseThrow(() -> new InvalidQuizStateException("Current question index is invalid"))
            .getQuestion();
    }

    public int questionCount(QuizSession session) {
        return (int) quizQuestionRepository.countByQuiz(session.getQuiz());
    }

    private QuizSessionResponse complete(QuizSession session) {
        session.setStatus(SessionStatus.COMPLETED);
        session.setEndedAt(LocalDateTime.now());
        session.setPausedRemainingMs(null);
        quizSessionRepository.save(session);
        publish(
            session,
            "/state",
            new QuizCompletedEvent("QUIZ_COMPLETED", session.getId(), session.getEndedAt(), leaderboardService.buildLeaderboard(session))
        );
        return toResponse(session);
    }

    private LocalDateTime currentDeadline(QuizSession session) {
        return session.getCurrentQuestionStartedAt().plus(Duration.ofMillis(questionTimeMs(session)));
    }

    private long questionTimeMs(QuizSession session) {
        return session.getQuiz().getTimePerQuestion() * 1000L;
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
        QuestionStartedEvent event = new QuestionStartedEvent(
            "QUESTION_STARTED",
            session.getId(),
            session.getCurrentQuestionIndex() + 1,
            questionCount(session),
            question.getId(),
            question.getText(),
            options(question),
            session.getCurrentQuestionStartedAt(),
            currentDeadline(session),
            session.getQuiz().getTimePerQuestion(),
            remainingMs(session)
        );
        publish(session, "/questions", event);
    }

    private static Map<String, String> options(Question question) {
        Map<String, String> options = new LinkedHashMap<>();
        options.put("A", question.getOptionA());
        options.put("B", question.getOptionB());
        options.put("C", question.getOptionC());
        options.put("D", question.getOptionD());
        return options;
    }

    /** Time left on the current question: frozen while paused, counting down while live. */
    private long remainingMs(QuizSession session) {
        if (session.getStatus() == SessionStatus.PAUSED && session.getPausedRemainingMs() != null) {
            return session.getPausedRemainingMs();
        }
        return Math.max(0, Duration.between(LocalDateTime.now(), currentDeadline(session)).toMillis());
    }

    private void publish(QuizSession session, String suffix, Object payload) {
        eventPublisher.publish(session.getId(), suffix, payload);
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
