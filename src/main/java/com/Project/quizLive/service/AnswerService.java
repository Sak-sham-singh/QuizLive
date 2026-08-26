package com.Project.quizLive.service;

import com.Project.quizLive.dto.AnswerRequest;
import com.Project.quizLive.dto.AnswerResponse;
import com.Project.quizLive.dto.LeaderboardEntryResponse;
import com.Project.quizLive.dto.LeaderboardResponse;
import com.Project.quizLive.dto.LeaderboardUpdatedEvent;
import com.Project.quizLive.dto.QuizResultResponse;
import com.Project.quizLive.dto.TeacherSessionResultsResponse;
import com.Project.quizLive.entity.Question;
import com.Project.quizLive.entity.QuizSession;
import com.Project.quizLive.entity.Role;
import com.Project.quizLive.entity.SessionStatus;
import com.Project.quizLive.entity.StudentAnswer;
import com.Project.quizLive.entity.User;
import com.Project.quizLive.exception.InvalidAnswerException;
import com.Project.quizLive.exception.InvalidQuizStateException;
import com.Project.quizLive.repository.ClassroomStudentRepository;
import com.Project.quizLive.repository.StudentAnswerRepository;
import jakarta.persistence.EntityManager;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AnswerService {

    private static final int CORRECT_POINTS = 10;
    private final CurrentUserService currentUserService;
    private final QuizSessionService quizSessionService;
    private final StudentAnswerRepository studentAnswerRepository;
    private final ClassroomStudentRepository classroomStudentRepository;
    private final LeaderboardService leaderboardService;
    private final SimpMessagingTemplate messagingTemplate;
    private final EntityManager entityManager;

    @Transactional
    public AnswerResponse submit(UUID sessionId, AnswerRequest request) {
        User student = currentUserService.currentUser(Role.STUDENT);
        QuizSession session = quizSessionService.getById(sessionId);
        classroomStudentRepository
            .findByClassroomAndStudent(session.getQuiz().getClassroom(), student)
            .orElseThrow(() -> new InvalidQuizStateException("Student is not allowed in this session"));
        if (session.getStatus() != SessionStatus.LIVE) {
            throw new InvalidQuizStateException("Session is not live");
        }

        Question currentQuestion = quizSessionService.getCurrentQuestion(session);
        if (!currentQuestion.getId().equals(request.questionId())) {
            throw new InvalidAnswerException("Submitted question is not currently active");
        }
        LocalDateTime startedAt = session.getCurrentQuestionStartedAt();
        if (startedAt == null) {
            throw new InvalidQuizStateException("Question timer was not initialized");
        }
        LocalDateTime deadline = startedAt.plusSeconds(session.getQuiz().getTimePerQuestion());
        LocalDateTime now = LocalDateTime.now();
        if (now.isAfter(deadline)) {
            throw new InvalidAnswerException("Answer submitted after deadline");
        }
        if (studentAnswerRepository.existsBySessionAndStudentAndQuestion(session, student, currentQuestion)) {
            throw new InvalidAnswerException("Student has already answered this question");
        }
        boolean isCorrect = request.selectedOption() == currentQuestion.getCorrectOption();
        long responseTime = Duration.between(startedAt, now).toMillis();

        try {
            StudentAnswer answer = studentAnswerRepository.save(
                StudentAnswer
                    .builder()
                    .session(session)
                    .student(student)
                    .question(currentQuestion)
                    .selectedOption(request.selectedOption())
                    .isCorrect(isCorrect)
                    .responseTime(responseTime)
                    .build()
            );
            LeaderboardResponse leaderboard = leaderboardService.buildLeaderboard(session);
            messagingTemplate.convertAndSend(
                "/topic/sessions/" + sessionId + "/leaderboard",
                new LeaderboardUpdatedEvent("LEADERBOARD_UPDATED", leaderboard)
            );
            return new AnswerResponse(
                answer.getId(),
                sessionId,
                currentQuestion.getId(),
                student.getId(),
                answer.getIsCorrect(),
                answer.getResponseTime(),
                answer.getAnsweredAt()
            );
        } catch (DataIntegrityViolationException ex) {
            throw new InvalidAnswerException("Duplicate answer submission detected");
        }
    }

    @Transactional(readOnly = true)
    public QuizResultResponse studentResult(UUID sessionId) {
        User student = currentUserService.currentUser(Role.STUDENT);
        QuizSession session = quizSessionService.getById(sessionId);
        classroomStudentRepository
            .findByClassroomAndStudent(session.getQuiz().getClassroom(), student)
            .orElseThrow(() -> new InvalidQuizStateException("Student is not allowed in this session"));
        entityManager.clear();
        return resultForStudent(session, student);
    }

    @Transactional(readOnly = true)
    public TeacherSessionResultsResponse teacherResults(UUID sessionId) {
        QuizSession session = quizSessionService.ownedSession(sessionId);
        List<StudentAnswer> answers = studentAnswerRepository.findBySession(session);
        Map<UUID, User> students = answers.stream().map(StudentAnswer::getStudent).collect(Collectors.toMap(User::getId, Function.identity(), (a, b) -> a));
        List<QuizResultResponse> results = students.values().stream().map(student -> resultForStudent(session, student)).toList();
        if (results.isEmpty()) {
            return new TeacherSessionResultsResponse(sessionId, 0, 0, 0, 0, results);
        }
        double avg = results.stream().mapToInt(QuizResultResponse::score).average().orElse(0.0);
        int max = results.stream().mapToInt(QuizResultResponse::score).max().orElse(0);
        int min = results.stream().mapToInt(QuizResultResponse::score).min().orElse(0);
        return new TeacherSessionResultsResponse(sessionId, results.size(), avg, max, min, results);
    }

    private QuizResultResponse resultForStudent(QuizSession session, User student) {
        List<StudentAnswer> answers = studentAnswerRepository.findBySessionAndStudent(session, student);
        int correct = (int) answers.stream().filter(a -> Boolean.TRUE.equals(a.getIsCorrect())).count();
        int totalQuestions = quizSessionService.questionCount(session);
        int wrong = answers.size() - correct;
        int score = correct * CORRECT_POINTS;
        double accuracy = totalQuestions == 0 ? 0 : (correct * 100.0) / totalQuestions;
        double avgResponse = answers.stream().mapToLong(StudentAnswer::getResponseTime).average().orElse(0.0);
        LeaderboardResponse leaderboard = leaderboardService.buildLeaderboard(session);
        int rank = leaderboard
            .entries()
            .stream()
            .filter(e -> e.studentId().equals(student.getId()))
            .mapToInt(LeaderboardEntryResponse::rank)
            .findFirst()
            .orElse(0);
        return new QuizResultResponse(
            session.getId(),
            student.getId(),
            student.getName(),
            score,
            rank,
            totalQuestions,
            correct,
            wrong,
            accuracy,
            avgResponse
        );
    }
}
