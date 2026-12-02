package com.agriquest.agriquest_backend;

import com.agriquest.agriquest_backend.entity.User;
import com.agriquest.agriquest_backend.security.AuthenticatedUser;
import com.agriquest.agriquest_backend.service.AuthService;
import okhttp3.MediaType;
import okhttp3.Protocol;
import okhttp3.Response;
import okhttp3.ResponseBody;
import okio.Buffer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.ai.openai.http.okhttp.OpenAiHttpClientBuilderCustomizer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.hamcrest.Matchers.startsWith;

@SpringBootTest(properties = "agribot.api-key=test-only")
@AutoConfigureMockMvc
class AiChatIntegrationTests {
    @Autowired MockMvc mvc;
    @Autowired AuthService auth;
    @Autowired ObjectMapper json;
    @Autowired Stub groq;

    static class Stub {
        final List<JsonNode> requests = new ArrayList<>();
        int status;
    }

    @TestConfiguration
    static class Transport {
        @Bean Stub stub() { return new Stub(); }

        @Bean OpenAiHttpClientBuilderCustomizer mockGroq(Stub stub, ObjectMapper json) {
            return builder -> builder.interceptor(chain -> {
                var request = chain.request();
                assertEquals("https://api.groq.com/openai/v1/chat/completions", request.url().toString());
                assertEquals("Bearer test-only", request.header("Authorization"));
                var buffer = new Buffer();
                request.body().writeTo(buffer);
                stub.requests.add(json.readTree(buffer.readUtf8()));
                if (stub.status == 0) throw new IOException("Simulated connection failure");
                String body = stub.status == 200 ? """
                        {"id":"chat-1","object":"chat.completion","created":1,"model":"qwen/qwen3.8-27b",
                         "choices":[{"index":0,"message":{"role":"assistant","content":"Mentor reply"},"finish_reason":"stop"}]}
                        """ : "{\"error\":{\"message\":\"Upstream test failure\"}}";
                return new Response.Builder().request(request).protocol(Protocol.HTTP_1_1).code(stub.status)
                        .message("Stub").body(ResponseBody.create(body, MediaType.get("application/json"))).build();
            });
        }
    }

    AuthenticatedUser account() {
        return AuthenticatedUser.from(auth.register("Learner", UUID.randomUUID() + "@example.test",
                "password123", User.Role.STUDENT));
    }

    org.springframework.test.web.servlet.ResultActions ask(AuthenticatedUser principal, String query) throws Exception {
        return mvc.perform(post("/api/ai/chat").with(user(principal)).with(csrf()).contentType("application/json")
                .content(json.writeValueAsString(Map.of("query", query))));
    }

    @Test
    void followUpsUseFourRecentExchangesFromOnlyThisAccount() throws Exception {
        groq.status = 200;
        var learner = account();
        var other = account();
        ask(other, "Private question").andExpect(status().isOk());
        for (int i = 0; i < 6; i++) {
            ask(learner, "Question " + i).andExpect(status().isOk())
                    .andExpect(jsonPath("$.response").value("Mentor reply"));
        }
        var request = groq.requests.getLast();
        assertEquals("qwen/qwen3.8-27b", request.get("model").asString());
        assertEquals(1024, request.get("max_completion_tokens").asInt());
        var messages = request.get("messages");
        assertEquals(10, messages.size());
        assertEquals("system", messages.get(0).get("role").asString());
        for (int i = 1; i <= 4; i++) {
            assertEquals("Question " + i, messages.get(2*i - 1).get("content").asString());
            assertEquals("assistant", messages.get(2*i).get("role").asString());
        }
        assertEquals("Question 5", messages.get(9).get("content").asString());
        mvc.perform(get("/api/ai/history").with(user(other))).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].query").value("Private question"));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 401, 404, 429, 503})
    void failuresProduceOneLabeledFallbackAndNoRetries(int statusCode) throws Exception {
        groq.status = statusCode;
        int before = groq.requests.size();
        var learner = account();
        ask(learner, "what is mean by irrigation").andExpect(status().isOk())
                .andExpect(jsonPath("$.fallbackReason").isNotEmpty())
                .andExpect(jsonPath("$.response", startsWith("[Rule-based fallback] Irrigation means")));
        assertEquals(before + 1, groq.requests.size());
        mvc.perform(get("/api/ai/history").with(user(learner))).andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void malformedHeaderCharactersProduceAnActionableReasonWithoutSendingARequest() {
        var connection = new com.agriquest.agriquest_backend.config.GroqChatConfig()
                .groqChatClient("masked\u2022value", "qwen/qwen3.8-27b", List.of());
        assertNull(connection.client());
        assertTrue(connection.unavailableReason().contains("GROQ_API_KEY contains invalid characters"));
    }

    @Test
    void validationSessionAndCsrfChecksRunBeforeGeneration() throws Exception {
        var learner = account();
        int before = groq.requests.size();
        ask(learner, " ").andExpect(status().isBadRequest());
        ask(learner, "x".repeat(2001)).andExpect(status().isBadRequest());
        mvc.perform(post("/api/ai/chat").with(user(learner))).andExpect(status().isForbidden());
        mvc.perform(get("/api/ai/history")).andExpect(status().isUnauthorized());
        assertEquals(before, groq.requests.size());
    }
}
