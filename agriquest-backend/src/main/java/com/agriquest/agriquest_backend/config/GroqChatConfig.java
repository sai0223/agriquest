package com.agriquest.agriquest_backend.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.openai.http.okhttp.OpenAiHttpClientBuilderCustomizer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;
import java.util.List;

@Configuration(proxyBeanMethods = false)
public class GroqChatConfig {
    public record MentorConnection(ChatClient client, String unavailableReason) {}

    @Bean
    public MentorConnection groqChatClient(@Value("${agribot.api-key:}") String key,
                                     @Value("${agribot.model:qwen/qwen3.8-27b}") String model,
                                     List<OpenAiHttpClientBuilderCustomizer> transportCustomizers) {
        if (key.isBlank()) {
            org.slf4j.LoggerFactory.getLogger(GroqChatConfig.class)
                    .warn("AgriBot started without GROQ_API_KEY. Groq chat is unavailable.");
            return new MentorConnection(null, "The running backend has no Groq API key.");
        }
        String token = key.strip();
        if (token.chars().anyMatch(c -> c <= 32 || c >= 127)) {
            return new MentorConnection(null, "GROQ_API_KEY contains invalid characters. Copy only the API key and restart the backend.");
        }
        var options = OpenAiChatOptions.builder()
                .baseUrl("https://api.groq.com/openai/v1")
                .apiKey(token)
                .model(model)
                .timeout(Duration.ofSeconds(25))
                .maxRetries(0)
                .maxCompletionTokens(1024);
        if ("qwen/qwen3.8-27b".equals(model)) options.reasoningEffort("none");
        var client = ChatClient.create(OpenAiChatModel.builder().options(options.build())
                .httpClientBuilderCustomizers(transportCustomizers).build());
        return new MentorConnection(client, null);
    }
}
