package com.pubquiz.backend;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Testbestanden gaan naar target/, niet naar je echte uploadmap
@SpringBootTest(properties = "app.upload-dir=target/test-uploads")
@AutoConfigureMockMvc
@Transactional
class MediaApiTest {

    @Autowired
    private MockMvc mockMvc;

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

    private MockMultipartFile file(String name, String contentType) {
        return new MockMultipartFile("file", name, contentType, "test".getBytes());
    }

    @Test
    void uploadedFileCanBeViewedWithoutLogin() throws Exception {
        String response = mockMvc.perform(multipart("/api/media")
                        .file(file("geluid.mp3", "audio/mpeg"))
                        .header(HttpHeaders.AUTHORIZATION, login()))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        mockMvc.perform(get(JsonPath.<String>read(response, "$.mediaUrl")))
                .andExpect(status().isOk())
                .andExpect(content().string("test"));
    }

    @Test
    void uploadWithoutLoginIsRejected() throws Exception {
        mockMvc.perform(multipart("/api/media").file(file("geluid.mp3", "audio/mpeg")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void unknownFileTypeIsRejected() throws Exception {
        mockMvc.perform(multipart("/api/media")
                        .file(file("pagina.html", "text/html"))
                        .header(HttpHeaders.AUTHORIZATION, login()))
                .andExpect(status().isBadRequest());
    }
}
