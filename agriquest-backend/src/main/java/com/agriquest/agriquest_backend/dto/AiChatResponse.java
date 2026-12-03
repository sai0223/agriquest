package com.agriquest.agriquest_backend.dto;

import com.agriquest.agriquest_backend.entity.AiChatLog;
import com.agriquest.agriquest_backend.service.Guidance;
import com.fasterxml.jackson.annotation.JsonUnwrapped;
import com.fasterxml.jackson.annotation.JsonInclude;

public record AiChatResponse(@JsonUnwrapped AiChatLog message,
        @JsonInclude(JsonInclude.Include.NON_NULL) Guidance guidance,
        @JsonInclude(JsonInclude.Include.NON_EMPTY) java.util.List<Guidance> guideChoices) {
    public AiChatResponse(AiChatLog message, Guidance guidance) {
        this(message, guidance, java.util.List.of());
    }
}
