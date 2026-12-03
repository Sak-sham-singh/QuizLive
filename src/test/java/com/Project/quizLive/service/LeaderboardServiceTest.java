package com.Project.quizLive.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.Project.quizLive.dto.LeaderboardResponse;
import com.Project.quizLive.entity.QuizSession;
import com.Project.quizLive.entity.SessionParticipant;
import com.Project.quizLive.entity.User;
import com.Project.quizLive.repository.SessionParticipantRepository;
import com.Project.quizLive.repository.StudentAnswerRepository;
import com.Project.quizLive.repository.StudentScore;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class LeaderboardServiceTest {

    @Mock
    private StudentAnswerRepository studentAnswerRepository;

    @Mock
    private SessionParticipantRepository sessionParticipantRepository;

    @InjectMocks
    private LeaderboardService leaderboardService;

    private final QuizSession session = QuizSession.builder().id(UUID.randomUUID()).build();

    @Test
    void shouldCalculateScoresFromAnswers() {
        UUID s1 = UUID.randomUUID();
        UUID s2 = UUID.randomUUID();
        when(sessionParticipantRepository.findWithStudentBySession(session)).thenReturn(List.of());
        when(studentAnswerRepository.aggregateScores(session)).thenReturn(
            List.of(new StudentScore(s1, "A", 1L, 2L, 1000.0), new StudentScore(s2, "B", 2L, 2L, 1000.0))
        );

        LeaderboardResponse response = leaderboardService.buildLeaderboard(session);
        assertThat(response.entries()).hasSize(2);
        assertThat(response.entries().getFirst().studentName()).isEqualTo("B");
        assertThat(response.entries().getFirst().score()).isEqualTo(20);
        assertThat(response.entries().get(1).score()).isEqualTo(10);
    }

    @Test
    void equalScoresShouldBeBrokenByFasterAverageResponse() {
        when(sessionParticipantRepository.findWithStudentBySession(session)).thenReturn(List.of());
        when(studentAnswerRepository.aggregateScores(session)).thenReturn(
            List.of(
                new StudentScore(UUID.randomUUID(), "Slow", 1L, 1L, 9000.0),
                new StudentScore(UUID.randomUUID(), "Fast", 1L, 1L, 2000.0)
            )
        );

        List<StudentStanding> standings = leaderboardService.standings(session);
        assertThat(standings).extracting(StudentStanding::studentName).containsExactly("Fast", "Slow");
        assertThat(standings).extracting(StudentStanding::rank).containsExactly(1, 2);
    }

    @Test
    void identicalScoreAndTimeShouldShareRank() {
        when(sessionParticipantRepository.findWithStudentBySession(session)).thenReturn(List.of());
        when(studentAnswerRepository.aggregateScores(session)).thenReturn(
            List.of(
                new StudentScore(UUID.randomUUID(), "A", 2L, 2L, 1500.0),
                new StudentScore(UUID.randomUUID(), "B", 2L, 2L, 1500.0),
                new StudentScore(UUID.randomUUID(), "C", 1L, 2L, 1500.0)
            )
        );

        assertThat(leaderboardService.standings(session)).extracting(StudentStanding::rank).containsExactly(1, 1, 3);
    }

    @Test
    void participantsWithoutAnswersShouldBeListedLast() {
        User idle = User.builder().id(UUID.randomUUID()).name("Idle").build();
        when(sessionParticipantRepository.findWithStudentBySession(session)).thenReturn(
            List.of(SessionParticipant.builder().session(session).student(idle).build())
        );
        when(studentAnswerRepository.aggregateScores(session)).thenReturn(
            List.of(new StudentScore(UUID.randomUUID(), "Wrong", 0L, 1L, 4000.0))
        );

        List<StudentStanding> standings = leaderboardService.standings(session);
        assertThat(standings).extracting(StudentStanding::studentName).containsExactly("Wrong", "Idle");
        assertThat(standings.get(1).score()).isZero();
    }
}
