package com.agriquest.agriquest_backend.controller;

import com.agriquest.agriquest_backend.entity.AiChatLog;
import com.agriquest.agriquest_backend.security.AuthenticatedUser;
import com.agriquest.agriquest_backend.service.AiChatService;
import java.io.IOException;
import java.io.InputStream;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import com.agriquest.agriquest_backend.exception.BadRequestException;
import com.agriquest.agriquest_backend.service.AiMentorService;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AiChatController {

    private final AiChatService aiChatService;

    private final ObjectMapper mapper;
    private static final int MAX_BODY_BYTES = 16 * 1024;

    @PostMapping("/chat")
    public ResponseEntity<com.agriquest.agriquest_backend.dto.AiChatResponse> chat(
            InputStream body,
            @AuthenticationPrincipal AuthenticatedUser principal
    ) throws IOException {
        byte[] bytes = body.readNBytes(MAX_BODY_BYTES + 1);
        if (bytes.length > MAX_BODY_BYTES) return ResponseEntity.status(413).build();
        JsonNode request;
        try {
            request = mapper.readTree(bytes);
        } catch (JacksonException ex) {
            throw new BadRequestException("Invalid chat JSON");
        }
        if (request == null || !request.isObject() || !request.path("query").isString()
                || !java.util.Set.of("query", "context").containsAll(request.propertyNames()))
            throw new BadRequestException("Expected a query and optional context");
        String query = request.get("query").asString();
        if (query.isBlank() || query.length() > 2000) throw new BadRequestException("Enter 1 to 2000 characters");
        return ResponseEntity.ok(aiChatService.chat(principal.id(), query.strip(), request.get("context")));
    }

    private final com.agriquest.agriquest_backend.service.VisionQuota visionQuota;
    @org.springframework.beans.factory.annotation.Value("${agribot.image-bytes:2097152}")
    private int maxImageBytes;
    @org.springframework.beans.factory.annotation.Value("${agribot.image-edge:1440}")
    private int maxImageEdge;

    @PostMapping(value="/analyse-screen",consumes="application/json")
    public ResponseEntity<?> analyse(InputStream body,@AuthenticationPrincipal AuthenticatedUser principal) throws IOException {
        int limit = Math.clamp(maxImageBytes,1024,2*1024*1024);
        int bodyLimit = 4*((limit+2)/3)+MAX_BODY_BYTES;
        byte[] raw = body.readNBytes(bodyLimit+1);
        if (raw.length>bodyLimit) return ResponseEntity.status(413).build();
        JsonNode request;
        try { request=mapper.readTree(raw); }
        catch (JacksonException ex) { throw new BadRequestException("Invalid visual request"); }
        if (request==null || !request.isObject() || !request.propertyNames().equals(java.util.Set.of("query","context","image","captureId"))
                || !request.path("captureId").asString("").matches("[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}")
                || !request.path("query").isString() || !request.path("image").isString())
            throw new BadRequestException("Expected question, page context and one image");
        var context=request.path("context");
        String query=request.path("query").asString().strip();
        long age=System.currentTimeMillis()-context.path("capturedAt").asLong(0);
        String route=context.path("route").asString("");
        if (query.isEmpty() || query.length()>2000 || route.isEmpty() || route.equals("/login") || route.equals("/register")
                || (route.equals("/farm") && !context.path("farm").path("availableActions").isArray()) || age < -30000 || age > 120000
                || context.toString().length()>MAX_BODY_BYTES)
            throw new BadRequestException("Capture the current AgriQuest page again and enter a valid question.");
        if (!visionQuota.reserve(principal.id(),request.path("captureId").asString())) return ResponseEntity.status(429).header("Retry-After","60")
                .body(Map.of("message","Visual request limit reached. Try again in a minute."));
        var image=com.agriquest.agriquest_backend.service.FarmImage.validate(request.path("image").asString(),limit,Math.clamp(maxImageEdge,128,1600));
        return ResponseEntity.ok(aiChatService.chat(principal.id(),query,context,image));
    }

    @ExceptionHandler(AiMentorService.Unavailable.class)
    public ResponseEntity<Map<String, String>> unavailable(AiMentorService.Unavailable error) {
        return ResponseEntity.status(error.status()).body(Map.of("message", error.getMessage()));
    }

    @PutMapping("/chat/{id}/feedback")
    public ResponseEntity<Void> rate(@PathVariable Long id,@RequestBody JsonNode feedback,@AuthenticationPrincipal AuthenticatedUser principal) {
        if (!feedback.isObject() || feedback.size()!=1 || !feedback.path("helpful").isBoolean()) return ResponseEntity.badRequest().build();
        return aiChatService.rate(principal.id(),id,feedback.get("helpful").asBoolean()) ? ResponseEntity.noContent().build() : ResponseEntity.notFound().build();
    }

    @GetMapping("/history")
    public ResponseEntity<List<AiChatLog>> getHistory(
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        return ResponseEntity.ok(aiChatService.getChatHistory(principal.id()));
    }
}
