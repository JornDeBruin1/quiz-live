package com.pubquiz.backend;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Integratietest: de hele app draait, inclusief beveiliging en database.
// @Transactional draait elke test na afloop terug, dus er blijft niets achter.
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class GameApiTest {

    @Autowired
    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper();

    // Registreert een nieuwe host, logt in en geeft de Authorization-header terug
    private String login() throws Exception {
        String username = "test-" + UUID.randomUUID().toString().substring(0, 8);
        String body = """
                {"username": "%s", "password": "geheim123"}
                """.formatted(username);

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated());

        String response = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return "Bearer " + JsonPath.<String>read(response, "$.token");
    }

    // Maakt een spel met de demovragen en geeft de gamecode terug
    private String createGame(String token) throws Exception {
        String response = mockMvc.perform(post("/api/games")
                        .header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return JsonPath.read(response, "$.gameCode");
    }

    private void join(String code, String name, int expectedStatus) throws Exception {
        mockMvc.perform(post("/api/games/{code}/players", code)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("name", name))))
                .andExpect(status().is(expectedStatus));
    }

    private String joinAndGetToken(String code, String name) throws Exception {
        String response = mockMvc.perform(post("/api/games/{code}/players", code)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("name", name))))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return JsonPath.read(response, "$.token");
    }

    @Test
    void nextQuestion_withoutToken_returns401() throws Exception {
        String code = createGame(login());

        mockMvc.perform(post("/api/games/{code}/next-question", code))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void nextQuestion_byOtherHost_returns403() throws Exception {
        String code = createGame(login());

        mockMvc.perform(post("/api/games/{code}/next-question", code)
                        .header(HttpHeaders.AUTHORIZATION, login()))
                .andExpect(status().isForbidden());
    }

    @Test
    void nextQuestion_whileQuestionActive_returns409() throws Exception {
        String token = login();
        String code = createGame(token);

        mockMvc.perform(post("/api/games/{code}/next-question", code)
                        .header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/games/{code}/next-question", code)
                        .header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isConflict());
    }

    @Test
    void join_withoutToken_returns200() throws Exception {
        String code = createGame(login());

        join(code, "Anna", 200);
    }

    @Test
    void join_withTakenName_returns409() throws Exception {
        String code = createGame(login());

        join(code, "Anna", 200);
        join(code, "anna", 409);
    }

    @Test
    void playerSession_restoresQuestionAnswerAndResults() throws Exception {
        String hostToken = login();
        String code = createGame(hostToken);
        String playerToken = joinAndGetToken(code, "Anna");

        mockMvc.perform(get("/api/games/{code}/players/session", code)
                        .header("X-Player-Token", "invalid-token"))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/games/{code}/next-question", code)
                        .header(HttpHeaders.AUTHORIZATION, hostToken))
                .andExpect(status().isOk());

        String activeSnapshot = mockMvc.perform(
                        get("/api/games/{code}/players/session", code)
                                .header("X-Player-Token", playerToken))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(JsonPath.<String>read(activeSnapshot, "$.gameState"))
                .isEqualTo("QUESTION_ACTIVE");
        assertThat(activeSnapshot).doesNotContain("\"correctAnswers\"");

        String answer = JsonPath.read(activeSnapshot, "$.currentQuestion.answers[0]");
        String answerRequest = objectMapper.writeValueAsString(
                Map.of("playerToken", playerToken, "answers", List.of(answer)));

        mockMvc.perform(post("/api/games/{code}/answer", code)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(answerRequest))
                .andExpect(status().isOk());

        String answeredSnapshot = mockMvc.perform(
                        get("/api/games/{code}/players/session", code)
                                .header("X-Player-Token", playerToken))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(JsonPath.<Boolean>read(answeredSnapshot, "$.hasAnswered")).isTrue();
        assertThat(JsonPath.<String>read(answeredSnapshot, "$.selectedAnswers[0]"))
                .isEqualTo(answer);
        assertThat(JsonPath.<String>read(answeredSnapshot, "$.gameState"))
                .isEqualTo("QUESTION_ENDED");

        mockMvc.perform(post("/api/games/{code}/show-results", code)
                        .header(HttpHeaders.AUTHORIZATION, hostToken))
                .andExpect(status().isOk());

        String resultsSnapshot = mockMvc.perform(
                        get("/api/games/{code}/players/session", code)
                                .header("X-Player-Token", playerToken))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(JsonPath.<String>read(resultsSnapshot, "$.questionResult.correctAnswers[0]"))
                .isNotBlank();
        assertThat(JsonPath.<String>read(resultsSnapshot, "$.selectedAnswers[0]"))
                .isEqualTo(answer);
        assertThat(resultsSnapshot).doesNotContain(playerToken);
    }
}