package com.Project.quizLive.service;

import com.Project.quizLive.dto.QuestionRequest;
import com.Project.quizLive.dto.QuestionResponse;
import com.Project.quizLive.entity.Question;
import com.Project.quizLive.entity.Role;
import com.Project.quizLive.entity.SessionStatus;
import com.Project.quizLive.entity.User;
import com.Project.quizLive.exception.InvalidQuizStateException;
import com.Project.quizLive.exception.QuestionNotFoundException;
import com.Project.quizLive.repository.QuestionRepository;
import com.Project.quizLive.repository.QuizQuestionRepository;
import com.Project.quizLive.repository.QuizSessionRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class QuestionService {

    private final QuestionRepository questionRepository;
    private final QuizQuestionRepository quizQuestionRepository;
    private final QuizSessionRepository quizSessionRepository;
    private final CurrentUserService currentUserService;
    private final ResponseMapper responseMapper;

    @Transactional
    public QuestionResponse create(QuestionRequest request) {
        User teacher = currentUserService.currentUser(Role.TEACHER);
        Question question = questionRepository.save(
            Question
                .builder()
                .text(request.text())
                .optionA(request.optionA())
                .optionB(request.optionB())
                .optionC(request.optionC())
                .optionD(request.optionD())
                .correctOption(request.correctOption())
                .subject(request.subject())
                .topic(request.topic())
                .difficulty(request.difficulty())
                .createdBy(teacher)
                .build()
        );
        return responseMapper.toQuestionResponse(question);
    }

    public List<QuestionResponse> list() {
        User teacher = currentUserService.currentUser(Role.TEACHER);
        return questionRepository.findByCreatedBy(teacher).stream().map(responseMapper::toQuestionResponse).toList();
    }

    public QuestionResponse get(UUID id) {
        User teacher = currentUserService.currentUser(Role.TEACHER);
        Question question = questionRepository
            .findByIdAndCreatedBy(id, teacher)
            .orElseThrow(() -> new QuestionNotFoundException("Question not found"));
        return responseMapper.toQuestionResponse(question);
    }

    @Transactional
    public QuestionResponse update(UUID id, QuestionRequest request) {
        User teacher = currentUserService.currentUser(Role.TEACHER);
        Question question = questionRepository
            .findByIdAndCreatedBy(id, teacher)
            .orElseThrow(() -> new QuestionNotFoundException("Question not found"));
        if (quizSessionRepository.existsSessionUsingQuestion(question, SessionStatus.ACTIVE)) {
            throw new InvalidQuizStateException("Question is used by a session that is not finished and cannot be edited");
        }
        question.setText(request.text());
        question.setOptionA(request.optionA());
        question.setOptionB(request.optionB());
        question.setOptionC(request.optionC());
        question.setOptionD(request.optionD());
        question.setCorrectOption(request.correctOption());
        question.setSubject(request.subject());
        question.setTopic(request.topic());
        question.setDifficulty(request.difficulty());
        return responseMapper.toQuestionResponse(questionRepository.save(question));
    }

    @Transactional
    public void delete(UUID id) {
        User teacher = currentUserService.currentUser(Role.TEACHER);
        Question question = questionRepository
            .findByIdAndCreatedBy(id, teacher)
            .orElseThrow(() -> new QuestionNotFoundException("Question not found"));
        if (quizQuestionRepository.existsByQuestion(question)) {
            throw new InvalidQuizStateException("Question is used by one or more quizzes and cannot be deleted");
        }
        questionRepository.delete(question);
    }
}
