package com.Project.quizLive.service;

import com.Project.quizLive.dto.AnswerRequest;
import com.Project.quizLive.dto.AnswerResponse;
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
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AnswerService {

    private final CurrentUserService currentUserService;
    private final QuizSessionService quizSessionService;
    private final StudentAnswerRepository studentAnswerRepository;
    private final ClassroomStudentRepository classroomStudentRepository;
    private final LeaderboardService leaderboardService;
    private final SessionEventPublisher eventPublisher;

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
            quizSessionService.ensureParticipant(session, student);
            StudentAnswer answer = studentAnswerRepository.saveAndFlush(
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
            // Sent only after this transaction commits (see SessionEventPublisher).
            eventPublisher.publish(
                sessionId,
                "/leaderboard",
                new LeaderboardUpdatedEvent("LEADERBOARD_UPDATED", leaderboardService.buildLeaderboard(session))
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

    public QuizResultResponse studentResult(UUID sessionId) {
        User student = currentUserService.currentUser(Role.STUDENT);
        QuizSession session = quizSessionService.getById(sessionId);
        classroomStudentRepository
            .findByClassroomAndStudent(session.getQuiz().getClassroom(), student)
            .orElseThrow(() -> new InvalidQuizStateException("Student is not allowed in this session"));
        int totalQuestions = quizSessionService.questionCount(session);
        return leaderboardService
            .standings(session)
            .stream()
            .filter(s -> s.studentId().equals(student.getId()))
            .findFirst()
            .map(s -> toResult(session, s, totalQuestions))
            // Never joined or answered: report an empty result with no rank.
            .orElseGet(() -> toResult(session, new StudentStanding(0, student.getId(), student.getName(), 0, 0, 0, 0.0), totalQuestions));
    }

    public TeacherSessionResultsResponse teacherResults(UUID sessionId) {
        QuizSession session = quizSessionService.ownedSession(sessionId);
        int totalQuestions = quizSessionService.questionCount(session);
        // One leaderboard computation for the whole class, instead of one per student.
        List<QuizResultResponse> results = leaderboardService
            .standings(session)
            .stream()
            .map(s -> toResult(session, s, totalQuestions))
            .toList();
        if (results.isEmpty()) {
            return new TeacherSessionResultsResponse(sessionId, 0, 0, 0, 0, results);
        }
        double avg = results.stream().mapToInt(QuizResultResponse::score).average().orElse(0.0);
        int max = results.stream().mapToInt(QuizResultResponse::score).max().orElse(0);
        int min = results.stream().mapToInt(QuizResultResponse::score).min().orElse(0);
        return new TeacherSessionResultsResponse(sessionId, results.size(), avg, max, min, results);
    }

    private QuizResultResponse toResult(QuizSession session, StudentStanding standing, int totalQuestions) {
        int correct = standing.correctAnswers();
        double accuracy = totalQuestions == 0 ? 0 : (correct * 100.0) / totalQuestions;
        return new QuizResultResponse(
            session.getId(),
            standing.studentId(),
            standing.studentName(),
            standing.score(),
            standing.rank(),
            totalQuestions,
            correct,
            standing.answeredQuestions() - correct,
            accuracy,
            standing.averageResponseTimeMs()
        );
    }
}
