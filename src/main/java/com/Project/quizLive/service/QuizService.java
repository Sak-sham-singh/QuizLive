package com.Project.quizLive.service;

import com.Project.quizLive.dto.QuizRequest;
import com.Project.quizLive.dto.QuizResponse;
import com.Project.quizLive.entity.Classroom;
import com.Project.quizLive.entity.Question;
import com.Project.quizLive.entity.Quiz;
import com.Project.quizLive.entity.QuizQuestion;
import com.Project.quizLive.entity.QuizStatus;
import com.Project.quizLive.entity.Role;
import com.Project.quizLive.entity.SessionStatus;
import com.Project.quizLive.entity.User;
import com.Project.quizLive.exception.ClassroomNotFoundException;
import com.Project.quizLive.exception.InvalidQuizStateException;
import com.Project.quizLive.exception.QuestionNotFoundException;
import com.Project.quizLive.exception.QuizNotFoundException;
import com.Project.quizLive.repository.ClassroomRepository;
import com.Project.quizLive.repository.QuestionRepository;
import com.Project.quizLive.repository.QuizQuestionRepository;
import com.Project.quizLive.repository.QuizRepository;
import com.Project.quizLive.repository.QuizSessionRepository;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class QuizService {

    private final QuizRepository quizRepository;
    private final ClassroomRepository classroomRepository;
    private final QuestionRepository questionRepository;
    private final QuizQuestionRepository quizQuestionRepository;
    private final QuizSessionRepository quizSessionRepository;
    private final CurrentUserService currentUserService;
    private final ResponseMapper responseMapper;

    @Transactional
    public QuizResponse create(QuizRequest request) {
        User teacher = currentUserService.currentUser(Role.TEACHER);
        Classroom classroom = classroomRepository
            .findById(request.classroomId())
            .filter(c -> c.getTeacher().getId().equals(teacher.getId()))
            .orElseThrow(() -> new ClassroomNotFoundException("Classroom not found or not owned by teacher"));

        Quiz quiz = quizRepository.save(
            Quiz
                .builder()
                .title(request.title())
                .description(request.description())
                .teacher(teacher)
                .classroom(classroom)
                .timePerQuestion(request.timePerQuestion())
                .status(QuizStatus.DRAFT)
                .build()
        );
        List<QuizQuestion> quizQuestions = buildQuizQuestions(quiz, request.questionIds(), teacher);
        quiz.setStatus(quizQuestions.isEmpty() ? QuizStatus.DRAFT : QuizStatus.READY);
        quizRepository.save(quiz);
        return responseMapper.toQuizResponse(quiz, quizQuestions);
    }

    public List<QuizResponse> list() {
        User teacher = currentUserService.currentUser(Role.TEACHER);
        return quizRepository
            .findByTeacher(teacher)
            .stream()
            .map(quiz -> responseMapper.toQuizResponse(quiz, quizQuestionRepository.findByQuizOrderByQuestionOrderAsc(quiz)))
            .toList();
    }

    public QuizResponse get(UUID id) {
        User teacher = currentUserService.currentUser(Role.TEACHER);
        Quiz quiz = quizRepository
            .findByIdAndTeacher(id, teacher)
            .orElseThrow(() -> new QuizNotFoundException("Quiz not found"));
        return responseMapper.toQuizResponse(quiz, quizQuestionRepository.findByQuizOrderByQuestionOrderAsc(quiz));
    }

    @Transactional
    public QuizResponse update(UUID id, QuizRequest request) {
        User teacher = currentUserService.currentUser(Role.TEACHER);
        Quiz quiz = quizRepository
            .findByIdAndTeacher(id, teacher)
            .orElseThrow(() -> new QuizNotFoundException("Quiz not found"));
        if (quizSessionRepository.existsByQuizAndStatusIn(quiz, SessionStatus.ACTIVE)) {
            throw new InvalidQuizStateException("Quiz has a session that is not finished and cannot be edited");
        }
        Classroom classroom = classroomRepository
            .findById(request.classroomId())
            .filter(c -> c.getTeacher().getId().equals(teacher.getId()))
            .orElseThrow(() -> new ClassroomNotFoundException("Classroom not found or not owned by teacher"));
        quiz.setTitle(request.title());
        quiz.setDescription(request.description());
        quiz.setClassroom(classroom);
        quiz.setTimePerQuestion(request.timePerQuestion());
        quizQuestionRepository.deleteByQuiz(quiz);
        // Hibernate runs inserts before deletes at flush; flush now so re-used orders don't collide.
        quizQuestionRepository.flush();
        List<QuizQuestion> quizQuestions = buildQuizQuestions(quiz, request.questionIds(), teacher);
        quiz.setStatus(quizQuestions.isEmpty() ? QuizStatus.DRAFT : QuizStatus.READY);
        quizRepository.save(quiz);
        return responseMapper.toQuizResponse(quiz, quizQuestions);
    }

    private List<QuizQuestion> buildQuizQuestions(Quiz quiz, List<UUID> questionIds, User teacher) {
        if (new HashSet<>(questionIds).size() != questionIds.size()) {
            throw new InvalidQuizStateException("A question can only appear once in a quiz");
        }
        List<QuizQuestion> rows = new ArrayList<>();
        int order = 1;
        for (UUID questionId : questionIds) {
            Question question = questionRepository
                .findByIdAndCreatedBy(questionId, teacher)
                .orElseThrow(() -> new QuestionNotFoundException("Question not found or not owned by teacher"));
            rows.add(QuizQuestion.builder().quiz(quiz).question(question).questionOrder(order++).build());
        }
        return quizQuestionRepository.saveAll(rows);
    }
}
