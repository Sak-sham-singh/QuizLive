package com.Project.quizLive.service;

import com.Project.quizLive.dto.LeaderboardEntryResponse;
import com.Project.quizLive.dto.LeaderboardResponse;
import com.Project.quizLive.entity.QuizSession;
import com.Project.quizLive.entity.SessionParticipant;
import com.Project.quizLive.entity.User;
import com.Project.quizLive.exception.QuizSessionNotFoundException;
import com.Project.quizLive.repository.QuizSessionRepository;
import com.Project.quizLive.repository.SessionParticipantRepository;
import com.Project.quizLive.repository.StudentAnswerRepository;
import com.Project.quizLive.repository.StudentScore;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class LeaderboardService {

    public static final int CORRECT_POINTS = 10;

    /**
     * Higher score first; on equal score the faster average response wins. Students who have not
     * answered anything sort last among equal scores. Name and id only make the order stable.
     */
    private static final Comparator<Row> RANKING = Comparator
        .comparingInt(Row::score)
        .reversed()
        .thenComparingDouble(Row::tiebreakTime)
        .thenComparing(Row::name, Comparator.nullsLast(Comparator.naturalOrder()))
        .thenComparing(Row::studentId);

    private final StudentAnswerRepository studentAnswerRepository;
    private final SessionParticipantRepository sessionParticipantRepository;
    private final QuizSessionRepository quizSessionRepository;
    private final CurrentUserService currentUserService;
    private final SessionAccessService sessionAccessService;

    /** Leaderboard for the REST endpoint: only people who may view the session get it. */
    public LeaderboardResponse leaderboardForCurrentUser(UUID sessionId) {
        User user = currentUserService.currentUser();
        QuizSession session = quizSessionRepository
            .findById(sessionId)
            .filter(s -> sessionAccessService.canView(s, user))
            // 404 rather than 403, so outsiders cannot probe which session ids exist.
            .orElseThrow(() -> new QuizSessionNotFoundException("Session not found"));
        return buildLeaderboard(session);
    }

    public LeaderboardResponse buildLeaderboard(QuizSession session) {
        List<LeaderboardEntryResponse> entries = standings(session)
            .stream()
            .map(s -> new LeaderboardEntryResponse(s.rank(), s.studentId(), s.studentName(), s.score()))
            .toList();
        return new LeaderboardResponse(session.getId(), entries);
    }

    /** Every participant and every student who answered, ranked. Equal score and time share a rank. */
    public List<StudentStanding> standings(QuizSession session) {
        Map<UUID, Row> rows = new LinkedHashMap<>();
        for (SessionParticipant participant : sessionParticipantRepository.findWithStudentBySession(session)) {
            User student = participant.getStudent();
            rows.put(student.getId(), new Row(student.getId(), student.getName(), 0, 0, 0.0));
        }
        for (StudentScore score : studentAnswerRepository.aggregateScores(session)) {
            rows.put(
                score.studentId(),
                new Row(
                    score.studentId(),
                    score.studentName(),
                    toInt(score.correctCount()),
                    toInt(score.answeredCount()),
                    score.avgResponseTimeMs() == null ? 0.0 : score.avgResponseTimeMs()
                )
            );
        }

        List<Row> sorted = new ArrayList<>(rows.values());
        sorted.sort(RANKING);

        List<StudentStanding> standings = new ArrayList<>(sorted.size());
        Row previous = null;
        int rank = 0;
        for (int i = 0; i < sorted.size(); i++) {
            Row row = sorted.get(i);
            boolean tied = previous != null && previous.score() == row.score() && previous.tiebreakTime() == row.tiebreakTime();
            if (!tied) {
                rank = i + 1;
            }
            standings.add(
                new StudentStanding(rank, row.studentId(), row.name(), row.score(), row.correct(), row.answered(), row.avgResponseTimeMs())
            );
            previous = row;
        }
        return standings;
    }

    private static int toInt(Long value) {
        return value == null ? 0 : value.intValue();
    }

    private record Row(UUID studentId, String name, int correct, int answered, double avgResponseTimeMs) {
        int score() {
            return correct * CORRECT_POINTS;
        }

        double tiebreakTime() {
            return answered == 0 ? Double.POSITIVE_INFINITY : avgResponseTimeMs;
        }
    }
}
