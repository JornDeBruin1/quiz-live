package com.pubquiz.backend.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import com.pubquiz.backend.api.model.AddQuestionRequest;
import com.pubquiz.backend.exception.ForbiddenException;
import com.pubquiz.backend.exception.InvalidQuestionException;
import com.pubquiz.backend.model.Question;
import com.pubquiz.backend.model.Quiz;
import com.pubquiz.backend.repository.QuizRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class QuizService {

    private final QuizRepository quizRepository;

    public QuizService(QuizRepository quizRepository) {
        this.quizRepository = quizRepository;
    }

    public Quiz createQuiz(String title, String ownerId) {
        Quiz quiz = new Quiz(UUID.randomUUID().toString(), title, ownerId);
        return quizRepository.save(quiz);
    }

    public List<Quiz> getQuizzesOf(String ownerId) {
        return quizRepository.findByOwnerId(ownerId);
    }

    // Zonder eigenaarscontrole: alleen voor intern gebruik (GameService leest hiermee de vragen)
    public Quiz getQuiz(String id) {
        return quizRepository.findById(id).orElse(null);
    }

    // null als de quiz niet bestaat, ForbiddenException als hij van een ander is
    public Quiz getOwnedQuiz(String id, String hostId) {
        Quiz quiz = quizRepository.findById(id).orElse(null);
        if (quiz != null && !quiz.isOwnedBy(hostId)) {
            throw new ForbiddenException();
        }
        return quiz;
    }
    
    // zonder media zodat de test niet faalt, maar de echte methode hieronder wordt gebruikt
    @Transactional
    public Question addQuestion(String quizId, String hostId, String text,
                                List<String> answers, String correctAnswer) {
        return addQuestion(quizId, hostId, text, answers, List.of(correctAnswer), null, null);
    }

    @Transactional
    public Question addQuestion(String quizId, String hostId, String text,
                                List<String> answers, List<String> correctAnswers,
                                String mediaType, String mediaUrl) {
        return addQuestion(quizId, hostId, text, answers, correctAnswers, mediaType, mediaUrl, false);
    }

    @Transactional
    public Question addQuestion(String quizId, String hostId, String text,
                                List<String> answers, List<String> correctAnswers,
                                String mediaType, String mediaUrl, boolean order) {
        Quiz quiz = quizRepository.findById(quizId).orElse(null);

        if (quiz == null) {
            return null;
        }
        if (!quiz.isOwnedBy(hostId)) {
            throw new ForbiddenException();
        }
        if (correctAnswers.isEmpty() || !answers.containsAll(correctAnswers)
                || correctAnswers.stream().distinct().count() != correctAnswers.size()) {
            throw new InvalidQuestionException();
        }
        // Type en bestand horen bij elkaar: allebei ingevuld of allebei leeg
        if ((mediaType == null) != (mediaUrl == null)) {
            throw new InvalidQuestionException();
        }

        if (answers.size() < 2) {
            throw new InvalidQuestionException();
        }

        Question question = new Question(UUID.randomUUID().toString(), text, answers, correctAnswers.get(0));
        question.setCorrectAnswers(correctAnswers);
        if (order) question.setType("ORDER");
        question.setMedia(mediaType, mediaUrl);
        quiz.addQuestion(question);
        quizRepository.save(quiz);
        return question;
    }

    // Vervangt titel en alle vragen in een keer; null als de quiz niet bestaat
    @Transactional
    public Quiz replaceQuiz(String quizId, String hostId, String title, List<AddQuestionRequest> requests) {
        Quiz quiz = getOwnedQuiz(quizId, hostId);
        if (quiz == null) {
            return null;
        }
        List<Question> questions = requests.stream().map(this::toQuestion).toList();
        quiz.setTitle(title);
        quiz.getQuestions().clear();
        questions.forEach(quiz::addQuestion);
        return quiz;
    }

    @Transactional
    public boolean deleteQuiz(String quizId, String hostId) {
        Quiz quiz = getOwnedQuiz(quizId, hostId);
        if (quiz == null) {
            return false;
        }
        quizRepository.delete(quiz);
        return true;
    }

    private Question toQuestion(AddQuestionRequest request) {
        List<String> answers = request.getAnswers();
        List<String> correct = request.getCorrectAnswers();
        boolean estimate = Boolean.TRUE.equals(request.getEstimate());
        boolean open = Boolean.TRUE.equals(request.getOpen());
        if (open && (estimate || answers.isEmpty() || !answers.equals(correct)
                || answers.stream().anyMatch(a -> Question.normalize(a).isEmpty()))) {
            throw new InvalidQuestionException();
        }
        if (estimate ? answers.size() != 1 || !answers.equals(correct)
                        || GameService.toNumber(answers.get(0)) == null
                : !open && answers.size() < 2) {
            throw new InvalidQuestionException();
        }
        if (correct.isEmpty() || !answers.containsAll(correct)
                || correct.stream().distinct().count() != correct.size()
                || (request.getMediaType() == null) != (request.getMediaUrl() == null)) {
            throw new InvalidQuestionException();
        }
        Question question = new Question(UUID.randomUUID().toString(), request.getText(),
                new ArrayList<>(answers), correct.get(0));
        question.setCorrectAnswers(correct);
        if (Boolean.TRUE.equals(request.getOrder())) question.setType("ORDER");
        if (open) question.setType("OPEN");
        if (estimate) {
            question.setType("ESTIMATE");
            String margin = request.getMargin();
            if (margin != null) {
                BigDecimal value = GameService.toNumber(margin);
                if (value == null || value.signum() < 0) {
                    throw new InvalidQuestionException();
                }
                question.setMargin(margin);
            }
        }
        question.setMedia(request.getMediaType(), request.getMediaUrl());
        question.setCategory(request.getCategory(), request.getCategoryImage());
        if ((request.getExplanationMediaType() == null) != (request.getExplanationMediaUrl() == null)) {
            throw new InvalidQuestionException();
        }
        question.setExplanation(request.getExplanation(),
                request.getExplanationMediaType(), request.getExplanationMediaUrl());
        return question;
    }
}
