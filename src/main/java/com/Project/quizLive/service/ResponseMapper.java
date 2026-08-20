package com.Project.quizLive.service;

import com.Project.quizLive.dto.ClassroomResponse;
import com.Project.quizLive.dto.QuestionOrderResponse;
import com.Project.quizLive.dto.QuestionResponse;
import com.Project.quizLive.dto.QuizResponse;
import com.Project.quizLive.dto.UserResponse;
import com.Project.quizLive.entity.Classroom;
import com.Project.quizLive.entity.Question;
import com.Project.quizLive.entity.Quiz;
import com.Project.quizLive.entity.QuizQuestion;
import com.Project.quizLive.entity.User;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class ResponseMapper {

    public UserResponse toUserResponse(User user) {
        return new UserResponse(user.getId(), user.getName(), user.getEmail(), user.getRole(), user.getCreatedAt());
    }

    public ClassroomResponse toClassroomResponse(Classroom classroom) {
        return new ClassroomResponse(
            classroom.getId(),
            classroom.getName(),
            classroom.getDescription(),
            classroom.getTeacher().getId(),
            classroom.getTeacher().getName(),
            classroom.getCreatedAt()
        );
    }

    public QuestionResponse toQuestionResponse(Question question) {
        return new QuestionResponse(
            question.getId(),
            question.getText(),
            question.getOptionA(),
            question.getOptionB(),
            question.getOptionC(),
            question.getOptionD(),
            question.getCorrectOption(),
            question.getSubject(),
            question.getTopic(),
            question.getDifficulty(),
            question.getCreatedBy().getId()
        );
    }

    public QuizResponse toQuizResponse(Quiz quiz, List<QuizQuestion> quizQuestions) {
        List<QuestionOrderResponse> questions = quizQuestions
            .stream()
            .map(q -> new QuestionOrderResponse(q.getQuestion().getId(), q.getQuestionOrder(), q.getQuestion().getText()))
            .toList();
        return new QuizResponse(
            quiz.getId(),
            quiz.getTitle(),
            quiz.getDescription(),
            quiz.getClassroom().getId(),
            quiz.getClassroom().getName(),
            quiz.getTimePerQuestion(),
            quiz.getStatus(),
            quiz.getCreatedAt(),
            questions
        );
    }
}
