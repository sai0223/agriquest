package com.agriquest.agriquest_backend.service;

import com.agriquest.agriquest_backend.entity.*;
import com.agriquest.agriquest_backend.exception.ResourceNotFoundException;
import com.agriquest.agriquest_backend.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.util.*;

@Service
@RequiredArgsConstructor
public class AiChatService {

    private final AiChatLogRepository chatLogRepo;
    private final UserRepository userRepo;

    private final AiMentorService mentor;

    public AiChatLog chat(Long userId, String query) {
        User user = userRepo.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));

        String roleContext = user.getRole().name();
        String response;
        String fallbackReason = null;
        try {
            response = mentor.reply(roleContext, query, () ->
                    chatLogRepo.findTop4ByUserIdOrderByCreatedAtDescIdDesc(userId));
        } catch (AiMentorService.Unavailable failure) {
            if (!mentor.fallbackEnabled()) throw failure;
            response = "[Rule-based fallback] " + RuleBasedResponder.generateResponse(query, roleContext);
            fallbackReason = failure.getMessage();
        }

        AiChatLog log = AiChatLog.builder()
                .user(user)
                .roleContext(roleContext)
                .query(query)
                .response(response)
                .build();

        AiChatLog saved = chatLogRepo.save(log);
        saved.setFallbackReason(fallbackReason);
        return saved;
    }

    public List<AiChatLog> getChatHistory(Long userId) {
        return chatLogRepo.findTop20ByUserIdOrderByCreatedAtDesc(userId);
    }

}
