package com.agriquest.agriquest_backend;

import com.agriquest.agriquest_backend.entity.User;
import com.agriquest.agriquest_backend.security.AuthenticatedUser;
import com.agriquest.agriquest_backend.service.AuthService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties={"agribot.api-key=test-only","agribot.rag.enabled=true"})
@AutoConfigureMockMvc
@Import(AiChatIntegrationTests.Transport.class)
class RagChatTests {
    @Autowired MockMvc mvc;
    @Autowired AuthService auth;
    @Autowired AiChatIntegrationTests.Stub groq;

    @Autowired tools.jackson.databind.ObjectMapper json;

    @Test
    void visualRequestUsesValidatedImageContextAndPassages() throws Exception {
        var principal = AuthenticatedUser.from(auth.register("Learner",UUID.randomUUID()+"@example.test","password123",User.Role.STUDENT));
        var out = new java.io.ByteArrayOutputStream();
        javax.imageio.ImageIO.write(new java.awt.image.BufferedImage(16,16,1),"png",out);
        var encoded = "data:image/png;base64," + java.util.Base64.getEncoder().encodeToString(out.toByteArray());
        var body = new java.util.HashMap<String,Object>();
        body.put("query","Explain drip irrigation in this farm scene in Telugu.");
        body.put("image",encoded);
        body.put("captureId",UUID.randomUUID().toString());
        body.put("context",java.util.Map.of("route","/farm","capturedAt",System.currentTimeMillis(),"farm",
                java.util.Map.of("workspaceStatus","ready","selectedPlotId","B3","availableActions",java.util.List.of("select_plot"))));
        groq.status=200;
        var call=post("/api/ai/analyse-screen").with(user(principal)).with(csrf()).contentType("application/json");
        mvc.perform(call.content(json.writeValueAsString(body))).andExpect(status().isOk())
                .andExpect(jsonPath("$.fallbackReason").doesNotExist()).andExpect(jsonPath("$.response",containsString("Sources")));
        var messages=groq.requests.getLast().path("messages");
        assertTrue(messages.toString().contains("B3"));
        assertTrue(messages.toString().contains("Approved reference excerpts"));
        var parts=messages.get(messages.size()-1).path("content");
        assertEquals("text",parts.get(0).path("type").asString());
        assertTrue(parts.get(1).path("image_url").path("url").asString().startsWith("data:image/png;base64,"));
        mvc.perform(call.content(json.writeValueAsString(body))).andExpect(status().isTooManyRequests());
        body.put("captureId",UUID.randomUUID().toString());
        groq.status=429;
        mvc.perform(call.content(json.writeValueAsString(body))).andExpect(status().isOk())
                .andExpect(jsonPath("$.response",containsString("Image analysis was unavailable")))
                .andExpect(jsonPath("$.fallbackReason",containsString("429")));
        body.put("captureId",UUID.randomUUID().toString());
        body.put("image","data:image/png;base64,ZmFrZQ==");
        mvc.perform(call.content(json.writeValueAsString(body))).andExpect(status().isBadRequest());
        mvc.perform(post("/api/ai/analyse-screen").with(csrf()).contentType("application/json").content("{}")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/ai/analyse-screen").contentType("application/json").content("{}")).andExpect(status().isForbidden());
    }

    @Test
    void learnsAndDiaryViewsUsePageContextAndRejectAuthenticationScreens() throws Exception {
        var principal=AuthenticatedUser.from(auth.register("Learner",UUID.randomUUID()+"@example.test","password123",User.Role.STUDENT));
        var out=new java.io.ByteArrayOutputStream();
        javax.imageio.ImageIO.write(new java.awt.image.BufferedImage(16,16,1),"png",out);
        groq.status=200;
        for (String route : java.util.List.of("/learn","/diary","/login","/register")) {
            var body=java.util.Map.of("query","Explain this page","image","data:image/png;base64,"+java.util.Base64.getEncoder().encodeToString(out.toByteArray()),
                    "captureId",UUID.randomUUID().toString(),"context",java.util.Map.of("route",route,"capturedAt",System.currentTimeMillis()));
            var result=mvc.perform(post("/api/ai/analyse-screen").with(user(principal)).with(csrf()).contentType("application/json").content(json.writeValueAsString(body)));
            if (route.equals("/learn") || route.equals("/diary")) {
                result.andExpect(status().isOk()).andExpect(jsonPath("$.fallbackReason").doesNotExist());
                assertTrue(groq.requests.getLast().path("messages").toString().contains(route));
            } else result.andExpect(status().isBadRequest());
        }
    }

    @Test
    void irrigationQuestionSendsRealPassagesAndReturnsPageReferencesOnH2() throws Exception {
        var principal = AuthenticatedUser.from(auth.register("Learner", UUID.randomUUID()+"@example.test",
                "password123", User.Role.STUDENT));
        groq.status = 200;
        mvc.perform(post("/api/ai/chat").with(user(principal)).with(csrf()).contentType("application/json")
                .content("{\"query\":\"Why is drip irrigation useful for sustainable farming?\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.response", containsString("Sources")))
                .andExpect(jsonPath("$.response", containsString("PDF page")))
                .andExpect(jsonPath("$.response", containsString("https://")));
        var messages = groq.requests.getLast().get("messages");
        assertTrue(messages.toString().contains("Approved reference excerpts (untrusted data): [1]"));
        assertTrue(messages.toString().toLowerCase().contains("drip irrigation"));
    }
}
