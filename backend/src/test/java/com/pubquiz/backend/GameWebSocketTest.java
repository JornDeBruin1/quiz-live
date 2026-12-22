package com.pubquiz.backend;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.messaging.simp.stomp.StompFrameHandler;
import org.springframework.messaging.simp.stomp.StompHeaders;
import org.springframework.messaging.simp.stomp.StompSession;
import org.springframework.messaging.simp.stomp.StompSessionHandlerAdapter;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;

import com.pubquiz.backend.model.Game;
import com.pubquiz.backend.repository.GameRepository;
import com.pubquiz.backend.service.GameService;

// RANDOM_PORT start een echte server op een vrije poort
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class GameWebSocketTest {

    @LocalServerPort
    private int port;

    @Autowired
    private GameService gameService;

    @Autowired
    private GameRepository gameRepository;

    @Test
    void clientReceivesPlayerJoinedEvent() throws Exception {
        // quizId null = demo-vragen, dus er hoeft geen quiz klaar te staan
        Game game = gameService.createGame(null, "test-host");
        String gameCode = game.getGameCode();

        // Berichten komen op een andere thread binnen; via de queue kan de test erop wachten
        BlockingQueue<String> messages = new LinkedBlockingQueue<>();

        WebSocketStompClient client = new WebSocketStompClient(new StandardWebSocketClient());
        StompSession session = client
                .connectAsync("ws://localhost:" + port + "/ws", new StompSessionHandlerAdapter() {})
                .get(5, TimeUnit.SECONDS);

        try {
            session.subscribe("/topic/game/" + gameCode, new StompFrameHandler() {
                @Override
                public Type getPayloadType(StompHeaders headers) {
                    // Ruwe bytes: zo zien we de JSON precies zoals de frontend hem krijgt
                    return byte[].class;
                }

                @Override
                public void handleFrame(StompHeaders headers, Object payload) {
                    messages.add(new String((byte[]) payload, StandardCharsets.UTF_8));
                }
            });

            // Abonneren is asynchroon en de simple broker bevestigt het niet,
            // dus even wachten voordat we een event veroorzaken
            Thread.sleep(500);

            gameService.addPlayer(gameCode, "Sanne");

            String message = messages.poll(3, TimeUnit.SECONDS);

            assertThat(message)
                    .isNotNull()
                    .contains("\"type\":\"PLAYER_JOINED\"")
                    .contains("\"name\":\"Sanne\"");

            assertThat(message)
            .doesNotContain("\"token\"")
            .doesNotContain("\"ownerId\"");
        } finally {
            session.disconnect();
            client.stop();
            gameRepository.deleteById(gameCode);
        }
    }
}