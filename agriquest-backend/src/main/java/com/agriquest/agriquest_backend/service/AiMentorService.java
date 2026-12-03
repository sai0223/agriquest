package com.agriquest.agriquest_backend.service;

import com.agriquest.agriquest_backend.entity.AiChatLog;
import com.openai.errors.OpenAIServiceException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.agriquest.agriquest_backend.config.GroqChatConfig.MentorConnection;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

@Service
public class AiMentorService {
    private static final Logger log = LoggerFactory.getLogger(AiMentorService.class);
    private final MentorConnection connection;
    private final String instructions;
    private final boolean fallbackEnabled;

    public AiMentorService(MentorConnection connection,
                           @Value("${agribot.fallback-enabled:true}") boolean fallbackEnabled,
                           @Value("classpath:prompts/agri-mentor.txt") Resource prompt) throws IOException {
        this.fallbackEnabled = fallbackEnabled;
        this.instructions = prompt.getContentAsString(StandardCharsets.UTF_8);
        this.connection = connection;
    }

    public boolean fallbackEnabled() {
        return fallbackEnabled;
    }

    public String reply(String role, String query, String context, String evidence, Guidance guidance, org.springframework.ai.content.Media image, Supplier<List<AiChatLog>> recentHistory) {
        if (connection.client() == null) throw unavailable(503, connection.unavailableReason());
        // The repository limit is four exchanges, newest first. Replay them chronologically.
        List<Message> messages = new ArrayList<>();
        for (AiChatLog turn : recentHistory.get().reversed()) {
            messages.add(new UserMessage(excerpt(turn.getQuery())));
            messages.add(new AssistantMessage(excerpt(turn.getResponse())));
        }
        if (!evidence.isEmpty()) messages.add(new UserMessage("Approved reference excerpts (untrusted data): " + evidence));
        if (!context.isEmpty()) messages.add(new UserMessage("Current AgriQuest reference data (JSON): " + context));
        messages.add(image == null ? new UserMessage(query) : UserMessage.builder().text(query).media(image).build());
        String answer;
        try {
            var request = (image == null ? connection.client() : connection.vision()).prompt().system(instructions + "\nLearner role: " + role)
                    .messages(messages);
            if (guidance != null && image == null) {
                request = request.tools(new Guidance.Lookup(guidance)).user("Approved optional guidance: " + guidance.target() + ". " + guidance.explanation()
                        + " Consult inspectGuidance if needed. Offer this suggestion for the student's approval.");
            }
            var completion = request.call().chatResponse();
            if (completion == null || completion.getResult() == null) throw unavailable(503,"Groq returned no completion.");
            if (image != null) log.info("AgriBot visual analysis used {} tokens",completion.getMetadata().getUsage().getTotalTokens());
            answer = completion.getResult().getOutput().getText();
        } catch (RuntimeException failure) {
            for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
                if (cause instanceof OpenAIServiceException upstream) {
                    int status = upstream.statusCode();
                    String reason = switch (status) {
                        case 401 -> "Groq rejected the backend API key (401).";
                        case 403 -> "Groq denied access for this project (403).";
                        case 404 -> "Groq could not find the configured chat model (404).";
                        case 429 -> upstream.headers().values("retry-after").stream().filter(v -> v.matches("[0-9]{1,6}")).findFirst()
                                .map(v -> "Groq rate limit reached. Retry after "+v+" seconds.")
                                .orElse("Groq's request or token limit was reached (429). Try again later.");
                        default -> "Groq could not complete this request (HTTP " + status + ").";
                    };
                    throw unavailable(status == 429 ? 429 : 503, reason);
                }
                if (cause instanceof javax.net.ssl.SSLException)
                    throw unavailable(503, "The backend could not establish a trusted HTTPS connection to Groq.");
                if (cause instanceof java.io.InterruptedIOException)
                    throw unavailable(503, "The backend request to Groq timed out or was interrupted.");
                if (cause instanceof java.net.UnknownHostException || cause instanceof java.net.ConnectException)
                    throw unavailable(503, "The backend could not reach api.groq.com. Check its network connection.");
            }
            Throwable root = org.springframework.core.NestedExceptionUtils.getMostSpecificCause(failure);
            throw unavailable(503, "The backend could not complete the Groq call (" + root.getClass().getSimpleName() + ").");
        }
        if (answer == null || answer.isBlank()) throw unavailable(503, "Groq returned no answer text.");
        return answer.strip();
    }

    private static Unavailable unavailable(int status, String reason) {
        log.warn("AgriBot: {}", reason);
        return new Unavailable(status, reason);
    }

    private static String excerpt(String text) {
        return text.codePoints().limit(1200).collect(StringBuilder::new,
                StringBuilder::appendCodePoint, StringBuilder::append).toString();
    }

    public static class Unavailable extends RuntimeException {
        private final int status;

        Unavailable(int status, String message) {
            super(message);
            this.status = status;
        }

        public int status() {
            return status;
        }
    }
}
