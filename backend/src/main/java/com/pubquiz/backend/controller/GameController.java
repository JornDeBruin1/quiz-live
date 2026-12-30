package com.pubquiz.backend.controller;

import com.pubquiz.backend.api.model.AvatarsResponse;
import com.pubquiz.backend.api.GamesApi;
import com.pubquiz.backend.api.model.AnswerRequest;
import com.pubquiz.backend.api.model.CreateGameRequest;
import com.pubquiz.backend.api.model.GameResponse;
import com.pubquiz.backend.api.model.JoinGameRequest;
import com.pubquiz.backend.api.model.JoinPlayerResponse;
import com.pubquiz.backend.api.model.PlayerSessionResponse;
import com.pubquiz.backend.config.CurrentHost;
import com.pubquiz.backend.mapper.GameMapper;
import com.pubquiz.backend.model.Game;
import com.pubquiz.backend.model.Player;
import com.pubquiz.backend.service.GameService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class GameController implements GamesApi {

    private final GameService gameService;
    private final GameMapper gameMapper;
    private final CurrentHost currentHost;

    public GameController(GameService gameService, GameMapper gameMapper, CurrentHost currentHost) {
        this.gameService = gameService;
        this.gameMapper = gameMapper;
        this.currentHost = currentHost;
    }

    @Override
    public ResponseEntity<GameResponse> createGame(CreateGameRequest createGameRequest) {
        Game game = gameService.createGame(createGameRequest.getQuizId(), currentHost.id());
        return ResponseEntity.ok(gameMapper.toGameResponse(game));
    }

    @Override
    public ResponseEntity<GameResponse> getGame(String code) {
        var snapshot = gameService.getGameSnapshot(code);

        if (snapshot == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(gameMapper.toGameResponse(snapshot));
    }

    @Override
    public ResponseEntity<JoinPlayerResponse> joinGame(
            String code,
            JoinGameRequest joinGameRequest
    ) {
        Player player = gameService.addPlayer(code, joinGameRequest.getName(), joinGameRequest.getAvatar());

        if (player == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(gameMapper.toJoinPlayerResponse(player));
    }

    @Override
    public ResponseEntity<AvatarsResponse> getAvatars(String code, String name) {
        var avatars = gameService.getAvatars(code, name);
        if (avatars == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(new AvatarsResponse()
                .taken(avatars.taken())
                .nameTaken(avatars.nameTaken()));
    }

    @Override
    public ResponseEntity<Void> removePlayer(String code, String name) {
        return gameService.removePlayer(code, name, currentHost.id())
                ? ResponseEntity.ok().build()
                : ResponseEntity.notFound().build();
    }

    // De host roept dit aan om de volgende vraag te starten
    @Override
    public ResponseEntity<Void> startNextQuestion(String code) {
        boolean success = gameService.startNextQuestion(code, currentHost.id());

        if (!success) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok().build();
    }

    @Override
    public ResponseEntity<Void> showResults(String code) {
        boolean success = gameService.showResults(code, currentHost.id());

        if (!success) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok().build();
    }

    @Override
    public ResponseEntity<Void> showStandings(String code) {
        return gameService.showStandings(code, currentHost.id())
                ? ResponseEntity.ok().build()
                : ResponseEntity.notFound().build();
    }

    @Override
    public ResponseEntity<Void> closeAnswers(String code) {
        boolean success = gameService.closeAnswers(code, currentHost.id());

        if (!success) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok().build();
    }

    // Een speler stuurt zijn antwoord in
    @Override
    public ResponseEntity<Void> submitAnswer(String code, AnswerRequest answerRequest) {
        boolean success = gameService.submitAnswer(
            code,
            answerRequest.getPlayerToken(),
            answerRequest.getAnswers(),
            Boolean.TRUE.equals(answerRequest.getJoker())
        );

        if (!success) {
            return ResponseEntity.badRequest().build();
        }

        return ResponseEntity.ok().build();
    }

    @Override
    public ResponseEntity<PlayerSessionResponse> getPlayerSession(
            String code,
            String xPlayerToken
    ) {
        var session = gameService.getPlayerSession(code, xPlayerToken);

        if (session == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(gameMapper.toPlayerSessionResponse(session));
    }
}