package com.pubquiz.backend;

import com.pubquiz.backend.model.Game;
import com.pubquiz.backend.model.Player;
import com.pubquiz.backend.repository.GameRepository;
import com.pubquiz.backend.service.GameService;
import com.pubquiz.backend.service.QuestionBank;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

// Bewust geen @Transactional: de andere threads moeten het spel in de database kunnen zien
@SpringBootTest
class GameConcurrencyTest {

    private static final String HOST_ID = "concurrency-host";
    private static final int PLAYERS = 20;

    @Autowired
    private GameService gameService;

    @Autowired
    private GameRepository gameRepository;

    @Autowired
    private QuestionBank questionBank;

    private String gameCode;

    @AfterEach
    void cleanUp() {
        if (gameCode != null) {
            gameRepository.deleteById(gameCode);
        }
    }

    @Test
    void submitAnswer_allPlayersAtOnce_losesNoAnswers() throws Exception {
        gameCode = gameService.createGame(null, HOST_ID).getGameCode();
        List<String> playerTokens = new ArrayList<>();
        for (int i = 0; i < PLAYERS; i++) {
            Player player = gameService.addPlayer(gameCode, "speler" + i);
            playerTokens.add(player.getToken());
        }

        gameService.startNextQuestion(gameCode, HOST_ID);
        String correctAnswer = questionBank.getQuestion(0).getCorrectAnswer();

        ExecutorService pool = Executors.newFixedThreadPool(PLAYERS);
        CountDownLatch startSignal = new CountDownLatch(1);
        List<Future<Boolean>> results = new ArrayList<>();
        try {
            for (String playerToken : playerTokens) {
                results.add(pool.submit(() -> {
                    startSignal.await();
                    return gameService.submitAnswer(gameCode, playerToken, correctAnswer);
                }));
            }

            startSignal.countDown();

            for (Future<Boolean> result : results) {
                assertThat(result.get(15, TimeUnit.SECONDS)).isTrue();
            }
        } finally {
            pool.shutdownNow();
        }

        Game game = gameRepository.findById(gameCode).orElseThrow();
        assertThat(game.getGameState()).isEqualTo("QUESTION_ENDED");
        assertThat(game.getPlayers())
                .hasSize(PLAYERS)
                .extracting(Player::getScore)
                .allMatch(score -> score > 0);
    }
}
