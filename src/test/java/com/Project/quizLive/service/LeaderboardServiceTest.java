package com.Project.quizLive.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.Project.quizLive.dto.LeaderboardResponse;
import com.Project.quizLive.entity.QuizSession;
import com.Project.quizLive.entity.StudentAnswer;
import com.Project.quizLive.entity.User;
import com.Project.quizLive.repository.StudentAnswerRepository;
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

    @InjectMocks
    private LeaderboardService leaderboardService;

    @Test
    void shouldCalculateScoresFromAnswers() {
        QuizSession session = QuizSession.builder().id(UUID.randomUUID()).build();
        User s1 = User.builder().id(UUID.randomUUID()).name("A").build();
        User s2 = User.builder().id(UUID.randomUUID()).name("B").build();

        StudentAnswer a1 = StudentAnswer.builder().session(session).student(s1).isCorrect(true).build();
        StudentAnswer a2 = StudentAnswer.builder().session(session).student(s1).isCorrect(false).build();
        StudentAnswer a3 = StudentAnswer.builder().session(session).student(s2).isCorrect(true).build();
        StudentAnswer a4 = StudentAnswer.builder().session(session).student(s2).isCorrect(true).build();
        when(studentAnswerRepository.findBySession(session)).thenReturn(List.of(a1, a2, a3, a4));

        LeaderboardResponse response = leaderboardService.buildLeaderboard(session);
        assertThat(response.entries()).hasSize(2);
        assertThat(response.entries().getFirst().studentName()).isEqualTo("B");
        assertThat(response.entries().getFirst().score()).isEqualTo(20);
        assertThat(response.entries().get(1).score()).isEqualTo(10);
    }
}
