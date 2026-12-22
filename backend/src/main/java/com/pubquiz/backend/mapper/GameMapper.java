package com.pubquiz.backend.mapper;

import com.pubquiz.backend.api.model.GameResponse;
import com.pubquiz.backend.api.model.GameState;
import com.pubquiz.backend.api.model.PlayerResponse;
import com.pubquiz.backend.model.Game;
import com.pubquiz.backend.model.Player;
import org.springframework.stereotype.Component;
import com.pubquiz.backend.api.model.JoinPlayerResponse;
import com.pubquiz.backend.api.model.PlayerQuestionResult;
import com.pubquiz.backend.api.model.PlayerQuestionSnapshot;
import com.pubquiz.backend.api.model.PlayerSessionResponse;
import com.pubquiz.backend.service.GameService.PlayerSessionSnapshot;
import java.util.List;

@Component
public class GameMapper {

    public GameResponse toGameResponse(Game game) {
        return new GameResponse()
                .gameCode(game.getGameCode())
                .players(game.getPlayers().stream().map(this::toPlayerResponse).toList())
                .gameState(GameState.fromValue(game.getGameState()))
                .currentQuestionIndex(game.getCurrentQuestionIndex())
                .questionDeadline(game.getQuestionDeadline())
                .questionStartTime(game.getQuestionStartTime())
                .quizId(game.getQuizId());
    }

    public PlayerResponse toPlayerResponse(Player player) {
        return new PlayerResponse()
                .name(player.getName())
                .score(player.getScore());
    }

    public JoinPlayerResponse toJoinPlayerResponse(Player player) {
        return new JoinPlayerResponse()
                .name(player.getName())
                .score(player.getScore())
                .token(player.getToken());
    }

    public PlayerSessionResponse toPlayerSessionResponse(PlayerSessionSnapshot session) {
        Game game = session.game();
        Player player = session.player();
        String state = game.getGameState();

        PlayerQuestionSnapshot questionSnapshot = null;
        if (session.currentQuestion() != null) {
            questionSnapshot = new PlayerQuestionSnapshot()
                    .text(session.currentQuestion().getText())
                    .answers(session.currentQuestion().getAnswers())
                    .deadline(game.getQuestionDeadline());
        }

        PlayerQuestionResult questionResult = null;
        if ("RESULTS_SHOWN".equals(state) && session.currentQuestion() != null) {
            questionResult = new PlayerQuestionResult()
                    .correctAnswer(session.currentQuestion().getCorrectAnswer())
                    .leaderboard(game.getPlayers().stream()
                            .map(this::toPlayerResponse)
                            .toList());
        }

        List<PlayerResponse> finalStandings = "GAME_FINISHED".equals(state)
                ? game.getPlayers().stream().map(this::toPlayerResponse).toList()
                : List.of();

        return new PlayerSessionResponse()
                .playerName(player.getName())
                .gameState(GameState.fromValue(state))
                .hasAnswered(game.hasPlayerAnswered(player.getToken()))
                .selectedAnswer(player.getLastSubmittedAnswer())
                .currentQuestion(questionSnapshot)
                .questionResult(questionResult)
                .finalStandings(finalStandings);
    }
}