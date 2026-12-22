package com.pubquiz.backend;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import com.pubquiz.backend.repository.GameRepository;
import com.pubquiz.backend.service.GameService;

// Validatie gebeurt in de controller, dus we testen via echte HTTP-verzoeken
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class JoinGameValidationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private GameService gameService;

    @Autowired
    private GameRepository gameRepository;

    private String gameCode;

    @BeforeEach
    void createGame() {
        gameCode = gameService.createGame(null, "test-host").getGameCode();
    }

    @AfterEach
    void deleteGame() {
        gameRepository.deleteById(gameCode);
    }

    @Test
    void normalNameIsAccepted() throws Exception {
        assertThat(join("{\"name\":\"Sanne\"}")).isEqualTo(200);
    }

    @Test
    void missingNameIsRejected() throws Exception {
        assertThat(join("{}")).isEqualTo(400);
    }

    @Test
    void blankNameIsRejected() throws Exception {
        assertThat(join("{\"name\":\"   \"}")).isEqualTo(400);
    }

    @Test
    void tooLongNameIsRejected() throws Exception {
        assertThat(join("{\"name\":\"" + "a".repeat(21) + "\"}")).isEqualTo(400);
    }

    private int join(String json) throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + "/api/games/" + gameCode + "/players"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();

        return HttpClient.newHttpClient()
                .send(request, HttpResponse.BodyHandlers.discarding())
                .statusCode();
    }
}