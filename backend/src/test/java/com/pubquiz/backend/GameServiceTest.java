package com.pubquiz.backend;

import com.pubquiz.backend.exception.ForbiddenException;
import com.pubquiz.backend.exception.GameFinishedException;
import com.pubquiz.backend.exception.InvalidGameStateException;
import com.pubquiz.backend.exception.PlayerNameTakenException;
import com.pubquiz.backend.exception.QuizNotFoundException;
import com.pubquiz.backend.model.Game;
import com.pubquiz.backend.model.GameEvent;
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
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GameServiceTest {

    private static final String GAME_CODE = "123456";
    private static final String HOST_ID = "host-1";

    @Mock
    private GameRepository gameRepository;

    @Mock
    private SimpMessagingTemplate messagingTemplate;

    @Mock
    private QuizService quizService;

    private GameService gameService;

    @BeforeEach
    void setUp() {
        gameService = new GameService(
                gameRepository,
                messagingTemplate,
                new QuestionBank(),
                quizService
        );
    }

    @Test
    void startNextQuestion_fromLobby_startsQuestionAndBroadcasts() {
        Game game = new Game(GAME_CODE, HOST_ID);
        when(gameRepository.findForUpdate(GAME_CODE)).thenReturn(Optional.of(game));

        boolean result = gameService.startNextQuestion(GAME_CODE, HOST_ID);

        assertThat(result).isTrue();
        assertThat(game.getGameState()).isEqualTo("QUESTION_ACTIVE");

        ArgumentCaptor<GameEvent> event = ArgumentCaptor.forClass(GameEvent.class);
        verify(messagingTemplate).convertAndSend(eq("/topic/game/" + GAME_CODE), event.capture());
        assertThat(event.getValue().getType()).isEqualTo("QUESTION_STARTED");
    }

    @Test
    void startNextQuestion_whileQuestionIsActive_isRejected() {
        Game game = new Game(GAME_CODE, HOST_ID);
        game.startNextQuestion(20);
        when(gameRepository.findForUpdate(GAME_CODE)).thenReturn(Optional.of(game));

        assertThatThrownBy(() -> gameService.startNextQuestion(GAME_CODE, HOST_ID))
                .isInstanceOf(InvalidGameStateException.class);

        assertThat(game.getCurrentQuestionIndex()).isZero();
        assertThat(game.getGameState()).isEqualTo("QUESTION_ACTIVE");
        verifyNoInteractions(messagingTemplate);
    }

    @Test
    void startNextQuestion_afterResultsShown_startsNextQuestion() {
        Game game = new Game(GAME_CODE, HOST_ID);
        game.startNextQuestion(20);
        game.endQuestion();
        game.showResults();
        when(gameRepository.findForUpdate(GAME_CODE)).thenReturn(Optional.of(game));

        boolean result = gameService.startNextQuestion(GAME_CODE, HOST_ID);

        assertThat(result).isTrue();
        assertThat(game.getCurrentQuestionIndex()).isEqualTo(1);
        assertThat(game.getGameState()).isEqualTo("QUESTION_ACTIVE");
    }

    @Test
    void startNextQuestion_byOtherHost_isForbidden() {
        Game game = new Game(GAME_CODE, HOST_ID);
        when(gameRepository.findForUpdate(GAME_CODE)).thenReturn(Optional.of(game));

        assertThatThrownBy(() -> gameService.startNextQuestion(GAME_CODE, "andere-host"))
                .isInstanceOf(ForbiddenException.class);

        assertThat(game.getGameState()).isEqualTo("LOBBY");
        verifyNoInteractions(messagingTemplate);
    }

    @Test
    void startNextQuestion_forUnknownGame_returnsFalse() {
        when(gameRepository.findForUpdate("000000")).thenReturn(Optional.empty());

        boolean result = gameService.startNextQuestion("000000", HOST_ID);

        assertThat(result).isFalse();
        verifyNoInteractions(messagingTemplate);
    }

    @Test
    void createGame_withUnknownQuizId_throwsQuizNotFound() {
        when(quizService.getOwnedQuiz("123123", HOST_ID)).thenReturn(null);

        assertThatThrownBy(() -> gameService.createGame("123123", HOST_ID))
                .isInstanceOf(QuizNotFoundException.class);

        verifyNoInteractions(gameRepository);
    }

    @Test
    void createGame_withoutQuizId_usesDemoQuestionsAndSkipsQuizLookup() {
        when(gameRepository.save(any(Game.class))).thenAnswer(inv -> inv.getArgument(0));

        Game game = gameService.createGame(null, HOST_ID);

        assertThat(game.getQuizId()).isNull();
        assertThat(game.getGameState()).isEqualTo("LOBBY");
        verifyNoInteractions(quizService);
    }

    @Test
    void createGame_withOwnedQuiz_linksQuizToGame() {
        Quiz quiz = new Quiz("quiz-1", "Testquiz", HOST_ID);
        when(quizService.getOwnedQuiz("quiz-1", HOST_ID)).thenReturn(quiz);
        when(gameRepository.save(any(Game.class))).thenAnswer(inv -> inv.getArgument(0));

        Game game = gameService.createGame("quiz-1", HOST_ID);

        assertThat(game.getQuizId()).isEqualTo("quiz-1");
    }

    @Test
    void submitAnswer_lastPlayerAnswers_endsQuestionEarly() {
        Game game = new Game(GAME_CODE, HOST_ID);
        Player anna = new Player("anna");
        Player bram = new Player("bram");
        game.addPlayer(anna);
        game.addPlayer(bram);
        game.startNextQuestion(20);
        when(gameRepository.findForUpdate(GAME_CODE)).thenReturn(Optional.of(game));
        String answer = demoAnswer();

        assertThat(gameService.submitAnswer(GAME_CODE, anna.getToken(), answer)).isTrue();
        assertThat(game.getGameState()).isEqualTo("QUESTION_ACTIVE");

        assertThat(gameService.submitAnswer(GAME_CODE, bram.getToken(), answer)).isTrue();
        assertThat(game.getGameState()).isEqualTo("QUESTION_ENDED");

        ArgumentCaptor<GameEvent> events = ArgumentCaptor.forClass(GameEvent.class);
        verify(messagingTemplate, times(3))
                .convertAndSend(eq("/topic/game/" + GAME_CODE), events.capture());
        assertThat(events.getAllValues()).extracting(GameEvent::getType)
                .containsExactly("ANSWER_SUBMITTED", "ANSWER_SUBMITTED", "ANSWERING_CLOSED");
    }

    @Test
    void submitAnswer_whileOtherPlayerStillToAnswer_keepsQuestionActive() {
        Game game = new Game(GAME_CODE, HOST_ID);
        Player anna = new Player("anna");
        game.addPlayer(anna);
        game.addPlayer(new Player("bram"));
        game.startNextQuestion(20);
        when(gameRepository.findForUpdate(GAME_CODE)).thenReturn(Optional.of(game));
        String answer = demoAnswer();

        gameService.submitAnswer(GAME_CODE, anna.getToken(), answer);

        assertThat(game.getGameState()).isEqualTo("QUESTION_ACTIVE");
        ArgumentCaptor<GameEvent> event = ArgumentCaptor.forClass(GameEvent.class);
        verify(messagingTemplate).convertAndSend(eq("/topic/game/" + GAME_CODE), event.capture());
        assertThat(event.getValue().getType()).isEqualTo("ANSWER_SUBMITTED");
    }

    @Test
    void startNextQuestion_whenQuestionEnded_isRejected() {
        Game game = new Game(GAME_CODE, HOST_ID);
        game.startNextQuestion(20);
        game.endQuestion();
        when(gameRepository.findForUpdate(GAME_CODE)).thenReturn(Optional.of(game));

        assertThatThrownBy(() -> gameService.startNextQuestion(GAME_CODE, HOST_ID))
                .isInstanceOf(InvalidGameStateException.class);

        assertThat(game.getCurrentQuestionIndex()).isZero();
        assertThat(game.getGameState()).isEqualTo("QUESTION_ENDED");
        verifyNoInteractions(messagingTemplate);
    }

    @Test
    void showResults_whenQuestionActive_isRejected() {
        Game game = new Game(GAME_CODE, HOST_ID);
        game.startNextQuestion(20);
        when(gameRepository.findForUpdate(GAME_CODE)).thenReturn(Optional.of(game));

        assertThatThrownBy(() -> gameService.showResults(GAME_CODE, HOST_ID))
                .isInstanceOf(InvalidGameStateException.class);

        assertThat(game.getGameState()).isEqualTo("QUESTION_ACTIVE");
        verifyNoInteractions(messagingTemplate);
    }

    @Test
    void showResults_byOtherHost_isForbidden() {
        Game game = new Game(GAME_CODE, HOST_ID);
        game.startNextQuestion(20);
        game.endQuestion();
        when(gameRepository.findForUpdate(GAME_CODE)).thenReturn(Optional.of(game));

        assertThatThrownBy(() -> gameService.showResults(GAME_CODE, "andere-host"))
                .isInstanceOf(ForbiddenException.class);

        assertThat(game.getGameState()).isEqualTo("QUESTION_ENDED");
        verifyNoInteractions(messagingTemplate);
    }

    @Test
    void showResults_forUnknownGame_returnsFalse() {
        when(gameRepository.findForUpdate("000000")).thenReturn(Optional.empty());

        boolean result = gameService.showResults("000000", HOST_ID);

        assertThat(result).isFalse();
        verifyNoInteractions(messagingTemplate);
    }

    @Test
    void showResults_whenQuestionEnded_broadcastsQuestionEnded() {
        Game game = new Game(GAME_CODE, HOST_ID);
        game.startNextQuestion(20);
        game.endQuestion();
        when(gameRepository.findForUpdate(GAME_CODE)).thenReturn(Optional.of(game));

        boolean result = gameService.showResults(GAME_CODE, HOST_ID);

        assertThat(result).isTrue();
        assertThat(game.getGameState()).isEqualTo("RESULTS_SHOWN");

        ArgumentCaptor<GameEvent> event = ArgumentCaptor.forClass(GameEvent.class);
        verify(messagingTemplate).convertAndSend(eq("/topic/game/" + GAME_CODE), event.capture());
        assertThat(event.getValue().getType()).isEqualTo("QUESTION_ENDED");
    }

    @Test
    void addPlayer_withNewName_addsPlayerAndBroadcasts() {
        Game game = new Game(GAME_CODE, HOST_ID);
        when(gameRepository.findForUpdate(GAME_CODE)).thenReturn(Optional.of(game));

        Player player = gameService.addPlayer(GAME_CODE, "Anna");

        assertThat(player.getName()).isEqualTo("Anna");
        assertThat(UUID.fromString(player.getToken())).isNotNull();
        assertThat(game.getPlayers()).hasSize(1);

        ArgumentCaptor<GameEvent> event = ArgumentCaptor.forClass(GameEvent.class);
        verify(messagingTemplate).convertAndSend(eq("/topic/game/" + GAME_CODE), event.capture());
        assertThat(event.getValue().getType()).isEqualTo("PLAYER_JOINED");
    }

    @Test
    void addPlayer_withSameName_isRejected() {
        Game game = new Game(GAME_CODE, HOST_ID);
        game.addPlayer(new Player("Anna"));
        when(gameRepository.findForUpdate(GAME_CODE)).thenReturn(Optional.of(game));

        assertThatThrownBy(() -> gameService.addPlayer(GAME_CODE, "Anna"))
                .isInstanceOf(PlayerNameTakenException.class);

        assertThat(game.getPlayers()).hasSize(1);
        verifyNoInteractions(messagingTemplate);
    }

    @Test
    void addPlayer_withDifferentCase_isRejected() {
        Game game = new Game(GAME_CODE, HOST_ID);
        game.addPlayer(new Player("Anna"));
        when(gameRepository.findForUpdate(GAME_CODE)).thenReturn(Optional.of(game));

        assertThatThrownBy(() -> gameService.addPlayer(GAME_CODE, "anna"))
                .isInstanceOf(PlayerNameTakenException.class);

        assertThat(game.getPlayers()).hasSize(1);
    }

    @Test
    void addPlayer_withSurroundingSpaces_trimsNameAndDetectsDuplicate() {
        Game game = new Game(GAME_CODE, HOST_ID);
        when(gameRepository.findForUpdate(GAME_CODE)).thenReturn(Optional.of(game));

        Player player = gameService.addPlayer(GAME_CODE, "  Anna ");
        assertThat(player.getName()).isEqualTo("Anna");

        assertThatThrownBy(() -> gameService.addPlayer(GAME_CODE, "ANNA  "))
                .isInstanceOf(PlayerNameTakenException.class);
    }

    @Test
    void addPlayer_forUnknownGame_returnsNull() {
        when(gameRepository.findForUpdate("000000")).thenReturn(Optional.empty());

        assertThat(gameService.addPlayer("000000", "Anna")).isNull();
        verifyNoInteractions(messagingTemplate);
    }

    @Test
    void submitAnswer_correctAnswer_scoresPointsAndRecordsTime() {
        Quiz quiz = new Quiz("quiz-1", "Testquiz", HOST_ID);
        quiz.addQuestion(new Question("q1", "Vraag?", List.of("a", "b"), "a"));
        when(quizService.getQuiz("quiz-1")).thenReturn(quiz);

        Game game = new Game(GAME_CODE, HOST_ID);
        game.setQuizId("quiz-1");
        Player anna = new Player("anna");
        Player bram = new Player("bram");
        game.addPlayer(anna);
        game.addPlayer(bram);
        game.startNextQuestion(20);
        when(gameRepository.findForUpdate(GAME_CODE)).thenReturn(Optional.of(game));

        gameService.submitAnswer(GAME_CODE, anna.getToken(), "a");
        gameService.submitAnswer(GAME_CODE, bram.getToken(), "b");

        assertThat(anna.getScore()).isGreaterThan(0);
        assertThat(anna.getTotalAnswerTimeMs()).isBetween(0L, 20_000L);
        assertThat(bram.getScore()).isZero();
        assertThat(bram.getTotalAnswerTimeMs()).isZero();
    }

    private Game activeGame() {
        Game game = new Game(GAME_CODE, HOST_ID);
        game.setQuizId("quiz-1");
        game.addPlayer(new Player("anna"));
        game.addPlayer(new Player("bram"));
        game.startNextQuestion(20);
        return game;
    }

    private void stubQuiz() {
        Quiz quiz = new Quiz("quiz-1", "Testquiz", HOST_ID);
        quiz.addQuestion(new Question("q1", "Vraag?", List.of("a", "b"), "a"));
        when(quizService.getQuiz("quiz-1")).thenReturn(quiz);
    }

    private String demoAnswer() {
        return new QuestionBank().getQuestion(0).getAnswers().get(0);
    }

    private int scoreAfter(long elapsedMs) {
        stubQuiz();
        Game game = spy(activeGame());
        long start = System.currentTimeMillis() - elapsedMs;
        doReturn(start).when(game).getQuestionStartTime();
        doReturn(start + 20_000).when(game).getQuestionDeadline();
        when(gameRepository.findForUpdate(GAME_CODE)).thenReturn(Optional.of(game));

        gameService.submitAnswer(
                GAME_CODE,
                game.findPlayer("anna").getToken(),
                "a"
        );

        return game.findPlayer("anna").getScore();
    }

    @Test
    void submitAnswer_immediately_scoresAlmostMaximum() {
        assertThat(scoreAfter(0)).isBetween(980, 1000);
    }

    @Test
    void submitAnswer_halfway_scoresAboutHalf() {
        assertThat(scoreAfter(10_000)).isBetween(480, 500);
    }

    @Test
    void submitAnswer_justBeforeDeadline_scoresMinimum() {
        assertThat(scoreAfter(19_900)).isEqualTo(100);
    }

    @Test
    void submitAnswer_afterDeadline_isRejected() {
        Game game = spy(activeGame());
        doReturn(true).when(game).isDeadlinePassed();
        when(gameRepository.findForUpdate(GAME_CODE)).thenReturn(Optional.of(game));

        assertThat(gameService.submitAnswer(
                GAME_CODE,
                game.findPlayer("anna").getToken(),
                "a"
        )).isFalse();

        assertThat(game.findPlayer("anna").getScore()).isZero();
        verifyNoInteractions(messagingTemplate);
    }

    @Test
    void submitAnswer_secondTime_isRejectedAndScoreUnchanged() {
        stubQuiz();
        Game game = activeGame();
        String annaToken = game.findPlayer("anna").getToken();
        when(gameRepository.findForUpdate(GAME_CODE)).thenReturn(Optional.of(game));

        gameService.submitAnswer(GAME_CODE, annaToken, "a");
        int firstScore = game.findPlayer("anna").getScore();

        assertThat(gameService.submitAnswer(GAME_CODE, annaToken, "a")).isFalse();
        assertThat(game.findPlayer("anna").getScore()).isEqualTo(firstScore);
    }

    @Test
    void submitAnswer_playerNameIsRejectedAsIdentity() {
        Game game = activeGame();
        when(gameRepository.findForUpdate(GAME_CODE)).thenReturn(Optional.of(game));

        assertThat(gameService.submitAnswer(GAME_CODE, "anna", "a")).isFalse();
        verifyNoInteractions(messagingTemplate);
    }

    @Test
    void submitAnswer_unknownToken_isRejected() {
        Game game = activeGame();
        when(gameRepository.findForUpdate(GAME_CODE)).thenReturn(Optional.of(game));

        assertThat(gameService.submitAnswer(GAME_CODE, "not-a-player-token", "a")).isFalse();
        verifyNoInteractions(messagingTemplate);
    }

    @Test
    void checkDeadlines_whenTimeIsUp_closesAnswering() {
        Game game = spy(activeGame());
        doReturn(true).when(game).isDeadlinePassed();
        when(gameRepository.findByGameState("QUESTION_ACTIVE")).thenReturn(List.of(game));

        gameService.checkDeadlines();

        assertThat(game.getGameState()).isEqualTo("QUESTION_ENDED");
        ArgumentCaptor<GameEvent> event = ArgumentCaptor.forClass(GameEvent.class);
        verify(messagingTemplate).convertAndSend(eq("/topic/game/" + GAME_CODE), event.capture());
        assertThat(event.getValue().getType()).isEqualTo("ANSWERING_CLOSED");
    }

    @Test
    void startNextQuestion_afterLastQuestion_finishesGameOnlyOnce() {
        stubQuiz();
        Game game = activeGame();
        game.endQuestion();
        game.showResults();
        when(gameRepository.findForUpdate(GAME_CODE)).thenReturn(Optional.of(game));

        gameService.startNextQuestion(GAME_CODE, HOST_ID);

        assertThat(game.getGameState()).isEqualTo("GAME_FINISHED");
        assertThatThrownBy(() -> gameService.startNextQuestion(GAME_CODE, HOST_ID))
                .isInstanceOf(InvalidGameStateException.class);
        verify(messagingTemplate, times(1))
                .convertAndSend(eq("/topic/game/" + GAME_CODE), any(GameEvent.class));
    }

    @Test
    void addPlayer_toFinishedGame_isRejected() {
        Game game = new Game(GAME_CODE, HOST_ID);
        game.finish();
        when(gameRepository.findForUpdate(GAME_CODE)).thenReturn(Optional.of(game));

        assertThatThrownBy(() -> gameService.addPlayer(GAME_CODE, "Anna"))
                .isInstanceOf(GameFinishedException.class);

        assertThat(game.getPlayers()).isEmpty();
        verifyNoInteractions(messagingTemplate);
    }

    @Test
    void submitAnswer_unknownChoice_isRejectedWithoutConsumingTurn() {
        stubQuiz();
        Game game = activeGame();
        String playerToken = game.findPlayer("anna").getToken();
        when(gameRepository.findForUpdate(GAME_CODE)).thenReturn(Optional.of(game));

        assertThat(gameService.submitAnswer(GAME_CODE, playerToken, "not-an-option"))
                .isFalse();

        assertThat(game.hasPlayerAnswered(playerToken)).isFalse();
        assertThat(game.findPlayer("anna").getScore()).isZero();
        verifyNoInteractions(messagingTemplate);
    }
}