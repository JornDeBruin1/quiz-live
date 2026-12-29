package com.pubquiz.backend;

import com.pubquiz.backend.exception.ForbiddenException;
import com.pubquiz.backend.exception.InvalidGameStateException;
import com.pubquiz.backend.model.Game;
import com.pubquiz.backend.model.Player;
import com.pubquiz.backend.model.Question;
import com.pubquiz.backend.model.Quiz;
import com.pubquiz.backend.repository.GameRepository;
import com.pubquiz.backend.service.GameService;
import com.pubquiz.backend.service.QuestionBank;
import com.pubquiz.backend.service.QuizService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CategoryAndPlayerTest {

    private static final String CODE = "123456";
    private static final String HOST = "host-1";

    @Mock
    private GameRepository gameRepository;
    @Mock
    private SimpMessagingTemplate messagingTemplate;
    @Mock
    private QuizService quizService;

    private GameService gameService;
    private Game game;

    @BeforeEach
    void setUp() {
        gameService = new GameService(gameRepository, messagingTemplate, new QuestionBank(), quizService);
        game = new Game(CODE, HOST);
        lenient().when(gameRepository.findForUpdate(CODE)).thenReturn(Optional.of(game));
    }

    @Test
    void categoryCard_isShownOnlyWhenTheCategoryChanges() {
        Quiz quiz = new Quiz("quiz-1", "Pubquiz", HOST);
        for (String category : List.of("Sport", "Sport", "Film")) {
            Question question = new Question("q" + quiz.getQuestions().size(), "Vraag", List.of("a", "b"), "a");
            question.setCategory(category, null);
            quiz.addQuestion(question);
        }
        game.setQuizId("quiz-1");
        when(quizService.getQuiz("quiz-1")).thenReturn(quiz);

        next(); // kaart Sport
        assertThat(game.getGameState()).isEqualTo("LOBBY");
        next(); // vraag 1
        assertThat(game.getCurrentQuestionIndex()).isZero();

        finishQuestion();
        next(); // zelfde categorie: meteen vraag 2
        assertThat(game.getCurrentQuestionIndex()).isEqualTo(1);

        finishQuestion();
        next(); // kaart Film
        assertThat(game.getGameState()).isEqualTo("RESULTS_SHOWN");
        assertThat(game.getCurrentQuestionIndex()).isEqualTo(1);
        next();
        assertThat(game.getCurrentQuestionIndex()).isEqualTo(2);
    }

    @Test
    void removePlayer_byOwnerInLobby_removesPlayer() {
        game.addPlayer(new Player("Sam"));

        assertThat(gameService.removePlayer(CODE, "Sam", HOST)).isTrue();
        assertThat(game.getPlayers()).isEmpty();
    }

    @Test
    void removePlayer_unknownName_returnsFalse() {
        assertThat(gameService.removePlayer(CODE, "Niemand", HOST)).isFalse();
    }

    @Test
    void removePlayer_byOtherHost_isForbidden() {
        game.addPlayer(new Player("Sam"));

        assertThatThrownBy(() -> gameService.removePlayer(CODE, "Sam", "host-2"))
                .isInstanceOf(ForbiddenException.class);
        assertThat(game.getPlayers()).hasSize(1);
    }

    @Test
    void removePlayer_duringQuestion_isRejected() {
        game.addPlayer(new Player("Sam"));
        game.startNextQuestion(20);

        assertThatThrownBy(() -> gameService.removePlayer(CODE, "Sam", HOST))
                .isInstanceOf(InvalidGameStateException.class);
    }

    @Test
    void estimate_closestScoresMost_andJokerDoubles() {
        Quiz quiz = new Quiz("quiz-1", "Pubquiz", HOST);
        Question question = new Question("q1", "Hoeveel?", List.of("100"), "100");
        question.setType("ESTIMATE");
        quiz.addQuestion(question);
        game.setQuizId("quiz-1");
        when(quizService.getQuiz("quiz-1")).thenReturn(quiz);
        Player near = new Player("Sam");
        Player far = new Player("Kim");
        game.addPlayer(near);
        game.addPlayer(far);

        next();
        gameService.submitAnswer(CODE, near.getToken(), List.of("99"), false);
        gameService.submitAnswer(CODE, far.getToken(), List.of("10,5"), true);

        assertThat(near.getScore()).isEqualTo(1000);
        assertThat(far.getScore()).isEqualTo(1500);
    }

    @Test
    void player_hasTwoJokers() {
        Player player = new Player("Sam");

        player.useJoker(0);
        assertThat(player.getJokersLeft()).isEqualTo(1);
        player.useJoker(3);
        assertThat(player.getJokersLeft()).isZero();
    }

    @Test
    void avatar_canOnlyBeTakenOnce() {
        gameService.addPlayer(CODE, "Sam", "het-brein");

        assertThatThrownBy(() -> gameService.addPlayer(CODE, "Kim", "het-brein"))
                .isInstanceOf(com.pubquiz.backend.exception.AvatarTakenException.class);
    }

    private void next() {
        gameService.startNextQuestion(CODE, HOST);
    }

    private void finishQuestion() {
        game.endQuestion();
        game.showResults();
    }
}
