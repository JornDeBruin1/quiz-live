package com.pubquiz.backend.mapper;

import com.pubquiz.backend.api.model.GameResponse;
import com.pubquiz.backend.api.model.GameState;
import com.pubquiz.backend.api.model.PlayerResponse;
import com.pubquiz.backend.model.Game;
import com.pubquiz.backend.model.Player;
import com.pubquiz.backend.model.Question;

import org.springframework.stereotype.Component;
import com.pubquiz.backend.api.model.JoinPlayerResponse;
import com.pubquiz.backend.api.model.PlayerQuestionResult;
import com.pubquiz.backend.api.model.PlayerQuestionSnapshot;
import com.pubquiz.backend.api.model.PlayerSessionResponse;
import com.pubquiz.backend.service.GameService.GameSnapshot;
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

    public GameResponse toGameResponse(GameSnapshot snapshot) {
        Game game = snapshot.game();
        GameResponse response = toGameResponse(game);
        Question question = snapshot.currentQuestion();

        if (question == null
                || !List.of("QUESTION_ACTIVE", "QUESTION_ENDED", "RESULTS_SHOWN")
                        .contains(game.getGameState())) {
            return response;
        }

        response.currentQuestion(new PlayerQuestionSnapshot()
                .text(question.getText())
                .answers(question.getDisplayAnswers(game.getGameCode()))
                .deadline(game.getQuestionDeadline())
                .mediaType(question.getMediaType())
                .mediaUrl(question.getMediaUrl())
                .multiple(question.getCorrectAnswers().size() > 1)
                .order(question.isOrder())
                .estimate(question.isEstimate())
                .open(question.isOpen())
                .jokerAllowed(game.isRoundStart()));

        if ("RESULTS_SHOWN".equals(game.getGameState())) {
            response.questionResult(new PlayerQuestionResult()
                    .correctAnswers(question.getCorrectAnswers())
                    .answerCounts(game.getAnswerCounts(question))
                    .explanation(question.getExplanation())
                    .explanationMediaType(question.getExplanationMediaType())
                    .explanationMediaUrl(question.getExplanationMediaUrl())
                    .leaderboard(game.getPlayers().stream()
                            .map(this::toPlayerResponse)
                            .toList()));
        }

        return response;
    }

    public PlayerResponse toPlayerResponse(Player player) {
        return new PlayerResponse()
                .name(player.getName())
                .avatar(player.getAvatar())
                .lastPoints(player.getLastPoints())
                .score(player.getScore());
    }

    public JoinPlayerResponse toJoinPlayerResponse(Player player) {
        return new JoinPlayerResponse()
                .name(player.getName())
                .avatar(player.getAvatar())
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
                    .answers(session.currentQuestion().getDisplayAnswers(game.getGameCode()))
                    .deadline(game.getQuestionDeadline())
                    .mediaType(session.currentQuestion().getMediaType())
                    .mediaUrl(session.currentQuestion().getMediaUrl())
                    .multiple(session.currentQuestion().getCorrectAnswers().size() > 1)
                    .order(session.currentQuestion().isOrder())
                    .estimate(session.currentQuestion().isEstimate())
                    .open(session.currentQuestion().isOpen())
                    .jokerAllowed(game.isRoundStart());
        }

        PlayerQuestionResult questionResult = null;
        if ("RESULTS_SHOWN".equals(state) && session.currentQuestion() != null) {
            questionResult = new PlayerQuestionResult()
                    .correctAnswers(session.currentQuestion().getCorrectAnswers())
                    .explanation(session.currentQuestion().getExplanation())
                    .explanationMediaType(session.currentQuestion().getExplanationMediaType())
                    .explanationMediaUrl(session.currentQuestion().getExplanationMediaUrl())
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
                .selectedAnswers(player.getSubmittedAnswers())
                .currentQuestion(questionSnapshot)
                .questionResult(questionResult)
                .finalStandings(finalStandings)
                .jokersLeft(player.getJokersLeft());
    }
}