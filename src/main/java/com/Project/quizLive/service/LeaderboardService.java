package com.Project.quizLive.service;

import com.Project.quizLive.dto.LeaderboardEntryResponse;
import com.Project.quizLive.dto.LeaderboardResponse;
import com.Project.quizLive.entity.QuizSession;
import com.Project.quizLive.entity.StudentAnswer;
import com.Project.quizLive.repository.StudentAnswerRepository;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class LeaderboardService {

    private static final int CORRECT_POINTS = 10;
    private final StudentAnswerRepository studentAnswerRepository;

    public LeaderboardResponse buildLeaderboard(QuizSession session) {
        List<StudentAnswer> answers = studentAnswerRepository.findBySession(session);
        Map<UUID, String> names = new HashMap<>();
        Map<UUID, Integer> scores = new HashMap<>();
        for (StudentAnswer answer : answers) {
            UUID studentId = answer.getStudent().getId();
            names.put(studentId, answer.getStudent().getName());
            int points = Boolean.TRUE.equals(answer.getIsCorrect()) ? CORRECT_POINTS : 0;
            scores.put(studentId, scores.getOrDefault(studentId, 0) + points);
        }

        List<Map.Entry<UUID, Integer>> sorted = new ArrayList<>(scores.entrySet());
        sorted.sort(Map.Entry.<UUID, Integer>comparingByValue(Comparator.reverseOrder()));

        List<LeaderboardEntryResponse> entries = new ArrayList<>();
        int rank = 1;
        for (Map.Entry<UUID, Integer> row : sorted) {
            entries.add(new LeaderboardEntryResponse(rank++, row.getKey(), names.get(row.getKey()), row.getValue()));
        }
        return new LeaderboardResponse(session.getId(), entries);
    }
}
