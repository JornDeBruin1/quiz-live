package com.pubquiz.backend.mapper;

import com.pubquiz.backend.api.model.QuestionResponse;
import com.pubquiz.backend.api.model.QuizResponse;
import com.pubquiz.backend.model.Question;
import com.pubquiz.backend.model.Quiz;
import org.springframework.stereotype.Component;

@Component
public class QuizMapper {

    public QuizResponse toQuizResponse(Quiz quiz) {
        return new QuizResponse()
                .id(quiz.getId())
                .title(quiz.getTitle())
                .questions(quiz.getQuestions().stream().map(this::toQuestionResponse).toList());
    }

    public QuestionResponse toQuestionResponse(Question question) {
        return new QuestionResponse()
                .id(question.getId())
                .order(question.isOrder())
                .estimate(question.isEstimate())
                .open(question.isOpen())
                .margin(question.getMargin())
                .explanation(question.getExplanation())
                .explanationMediaType(question.getExplanationMediaType())
                .explanationMediaUrl(question.getExplanationMediaUrl())
                .text(question.getText())
                .category(question.getCategory())
                .categoryImage(question.getCategoryImage())
                .answers(question.getAnswers())
                .correctAnswers(question.getCorrectAnswers())
                .mediaType(question.getMediaType())
                .mediaUrl(question.getMediaUrl());
    }
}