package com.pubquiz.backend;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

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

    // Registreert een nieuwe host, logt in en geeft de Authorization-header terug
    private String login() throws Exception {
        String username = "test-" + UUID.randomUUID().toString().substring(0, 8);
        String body = """
                {"username": "%s", "password": "geheim123"}
                """.formatted(username);

        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());

        String response = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        return "Bearer " + JsonPath.<String>read(response, "$.token");
    }

    // Maakt een spel met de demovragen en geeft de gamecode terug
    private String createGame(String token) throws Exception {
        String response = mockMvc.perform(post("/api/games")
                        .header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        return JsonPath.read(response, "$.gameCode");
    }

    private void join(String code, String name, int expectedStatus) throws Exception {
        mockMvc.perform(post("/api/games/{code}/players", code)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"" + name + "\"}"))
                .andExpect(status().is(expectedStatus));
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
}