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
    public record MentorConnection(ChatClient client, ChatClient vision, String unavailableReason) {}

    @Bean
    public MentorConnection groqChatClient(@Value("${agribot.api-key:}") String key,
                                     @Value("${agribot.model:qwen/qwen3.8-27b}") String model,
                                     @Value("${agribot.vision-model:qwen/qwen3.8-27b}") String visionModel,
                                     @Value("${agribot.vision-tokens:768}") int visionTokens,
                                     List<OpenAiHttpClientBuilderCustomizer> transportCustomizers) {
        if (key.isBlank()) {
            org.slf4j.LoggerFactory.getLogger(GroqChatConfig.class)
                    .warn("AgriBot started without GROQ_API_KEY. Groq chat is unavailable.");
            return new MentorConnection(null, null, "The running backend has no Groq API key.");
        }
        String token = key.strip();
        if (token.chars().anyMatch(c -> c <= 32 || c >= 127)) {
            return new MentorConnection(null, null, "GROQ_API_KEY contains invalid characters. Copy only the API key and restart the backend.");
        }
        return new MentorConnection(client(token,model,1024,transportCustomizers),
                client(token,visionModel,visionTokens,transportCustomizers),null);
    }

    private ChatClient client(String token,String model,int tokens,List<OpenAiHttpClientBuilderCustomizer> transportCustomizers) {
        var options = OpenAiChatOptions.builder()
                .baseUrl("https://api.groq.com/openai/v1")
                .apiKey(token)
                .model(model)
                .timeout(Duration.ofSeconds(25))
                .maxRetries(0)
                .maxCompletionTokens(tokens);
        if ("qwen/qwen3.8-27b".equals(model)) options.reasoningEffort("none");
        return ChatClient.create(OpenAiChatModel.builder().options(options.build())
                .httpClientBuilderCustomizers(transportCustomizers).build());
    }
}
