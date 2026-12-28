package com.pubquiz.backend;

import com.pubquiz.backend.api.model.AddQuestionRequest;
import com.pubquiz.backend.exception.ForbiddenException;
import com.pubquiz.backend.exception.InvalidQuestionException;
import com.pubquiz.backend.model.Question;
import com.pubquiz.backend.model.Quiz;
import com.pubquiz.backend.repository.QuizRepository;
import com.pubquiz.backend.service.QuizService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class QuizEditTest {

    private static final String QUIZ_ID = "quiz-1";
    private static final String HOST = "host-1";

    @Mock
    private QuizRepository quizRepository;

    private QuizService quizService;
    private Quiz quiz;

    @BeforeEach
    void setUp() {
        quizService = new QuizService(quizRepository);
        quiz = new Quiz(QUIZ_ID, "Oud", HOST);
        quiz.addQuestion(new Question("q1", "Oude vraag", List.of("a", "b"), "a"));
        when(quizRepository.findById(QUIZ_ID)).thenReturn(Optional.of(quiz));
    }

    @Test
    void replaceQuiz_replacesTitleAndQuestions() {
        AddQuestionRequest request = request("b");
        request.setCategory("Sport");

        quizService.replaceQuiz(QUIZ_ID, HOST, "Nieuw", List.of(request));

        assertThat(quiz.getTitle()).isEqualTo("Nieuw");
        assertThat(quiz.getQuestions()).singleElement().satisfies(question -> {
            assertThat(question.getText()).isEqualTo("Nieuwe vraag");
            assertThat(question.getCorrectAnswers()).containsExactly("b");
            assertThat(question.getCategory()).isEqualTo("Sport");
        });
    }

    @Test
    void replaceQuiz_withInvalidQuestion_keepsOldQuiz() {
        List<AddQuestionRequest> requests = List.of(request("bestaat niet"));

        assertThatThrownBy(() -> quizService.replaceQuiz(QUIZ_ID, HOST, "Nieuw", requests))
                .isInstanceOf(InvalidQuestionException.class);
        assertThat(quiz.getTitle()).isEqualTo("Oud");
        assertThat(quiz.getQuestions()).hasSize(1);
    }

    @Test
    void replaceQuiz_byOtherHost_isForbidden() {
        List<AddQuestionRequest> requests = List.of(request("a"));

        assertThatThrownBy(() -> quizService.replaceQuiz(QUIZ_ID, "host-2", "Nieuw", requests))
                .isInstanceOf(ForbiddenException.class);
        assertThat(quiz.getTitle()).isEqualTo("Oud");
    }

    @Test
    void deleteQuiz_byOwner_deletes() {
        assertThat(quizService.deleteQuiz(QUIZ_ID, HOST)).isTrue();
        verify(quizRepository).delete(quiz);
    }

    @Test
    void deleteQuiz_byOtherHost_isForbidden() {
        assertThatThrownBy(() -> quizService.deleteQuiz(QUIZ_ID, "host-2"))
                .isInstanceOf(ForbiddenException.class);
        verify(quizRepository, never()).delete(any(Quiz.class));
    }

    private AddQuestionRequest request(String correct) {
        AddQuestionRequest request = new AddQuestionRequest();
        request.setText("Nieuwe vraag");
        request.setAnswers(List.of("a", "b"));
        request.setCorrectAnswers(List.of(correct));
        return request;
    }
}
