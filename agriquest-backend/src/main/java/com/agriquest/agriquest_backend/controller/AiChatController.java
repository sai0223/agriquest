package com.agriquest.agriquest_backend.controller;

import com.agriquest.agriquest_backend.entity.AiChatLog;
import com.agriquest.agriquest_backend.security.AuthenticatedUser;
import com.agriquest.agriquest_backend.service.AiChatService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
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

    public record ChatRequest(@NotBlank @Size(max = 2000) String query) {}

    @PostMapping("/chat")
    public ResponseEntity<AiChatLog> chat(
            @Valid @RequestBody ChatRequest req,
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        return ResponseEntity.ok(aiChatService.chat(principal.id(), req.query().strip()));
    }

    @ExceptionHandler(AiMentorService.Unavailable.class)
    public ResponseEntity<Map<String, String>> unavailable(AiMentorService.Unavailable error) {
        return ResponseEntity.status(error.status()).body(Map.of("message", error.getMessage()));
    }

    @GetMapping("/history")
    public ResponseEntity<List<AiChatLog>> getHistory(
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        return ResponseEntity.ok(aiChatService.getChatHistory(principal.id()));
    }
}
