package com.agriquest.agriquest_backend.service;

import com.agriquest.agriquest_backend.entity.*;
import com.agriquest.agriquest_backend.exception.ResourceNotFoundException;
import com.agriquest.agriquest_backend.repository.*;
import lombok.RequiredArgsConstructor;
import com.agriquest.agriquest_backend.dto.AiChatResponse;
import org.springframework.stereotype.Service;
import java.util.*;

@Service
@RequiredArgsConstructor
public class AiChatService {

    private final AiChatLogRepository chatLogRepo;
    private final UserRepository userRepo;

    private final AiMentorService mentor;

    private final com.agriquest.agriquest_backend.rag.KnowledgeBase knowledge;
    private final LearningTopicRepository lessons;
    private final tools.jackson.databind.ObjectMapper json;
    private final TutorContextBuilder contextBuilder;

    public AiChatResponse chat(Long userId, String query, tools.jackson.databind.JsonNode context) {
        return chat(userId,query,context,null);
    }

    public AiChatResponse chat(Long userId,String query,tools.jackson.databind.JsonNode context,org.springframework.ai.content.Media image) {
        User user = userRepo.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));

        String roleContext = user.getRole().name();
        String snapshot = contextBuilder.build(context, user);
        var reference = snapshot.isEmpty() ? json.createObjectNode() : json.readTree(snapshot);
        String category = reference.path("tutoring").path("recommendedCategory").asString("");
        var guidance = Guidance.resolve(query, reference, roleContext,
                () -> lessons.findFirstByCategoryOrderByIdAsc(category).or(lessons::findFirstByOrderByIdAsc).map(t -> t.getId()).orElse(null));
        if (guidance != null && guidance.type().equals("RECOMMEND_LESSON")) {
            var topic=lessons.findById(Long.parseLong(guidance.target())).orElseThrow();
            String reason=topic.getCategory().equals(category) ? " It matches the category suggested by your farm conditions or recent quiz results." : "";
            guidance=new Guidance(guidance.type(),guidance.target(),"Open "+topic.getTitle()+"."+reason);
        }
        boolean graded = "active_quiz".equals(reference.path("activity").path("mode").asString(""));
        boolean clarify = !graded && image == null && !reference.path("route").asString("").isEmpty()
                && !reference.has("snapshot") && Guidance.asksForDestination(query);
        var choices = new ArrayList<Guidance>();
        if (clarify) {
            var progress = Guidance.resolve("show progress", reference, roleContext, () -> null);
            var harvest = Guidance.resolve("show harvest", reference, roleContext, () -> null);
            if (progress != null) choices.add(progress);
            if (harvest != null) choices.add(harvest);
        }
        var sources = graded || !choices.isEmpty() ? java.util.List.<org.springframework.ai.document.Document>of() : knowledge.retrieve(query, snapshot);
        String response;
        String fallbackReason = null;
        if (graded) {
            guidance=null;
            response="For this graded quiz, identify the farming concept in the question. Recall the relevant lesson and explain to yourself why each option fits or conflicts with it. After submission we can review your reasoning.";
        } else if (!choices.isEmpty()) {
            response = query.matches("(?s).*[ఀ-౿].*")
                    ? "ఏది చూపించాలి? కింద ఎంచుకుంటే సంబంధిత బటన్‌ను హైలైట్ చేస్తాను."
                    : "Which feature did you mean? Choose one and I’ll highlight where to find it.";
        } else try {
            response = mentor.reply(roleContext, query, snapshot, knowledge.evidence(sources), guidance, image, () ->
                    chatLogRepo.findTop4ByUserIdOrderByCreatedAtDescIdDesc(userId));
        } catch (AiMentorService.Unavailable failure) {
            if (!mentor.fallbackEnabled()) throw failure;
            response = "[Rule-based fallback] " + (guidance == null ? RuleBasedResponder.generateResponse(query, roleContext) : guidance.explanation());
            fallbackReason = failure.getMessage();
        }

        if (image != null && fallbackReason != null) {
            var farm = context.path("farm");
            String plot = farm.path("selectedPlotId").asString("");
            String crop = farm.path("cropId").asString("");
            response = "Image analysis was unavailable. " + (plot.isEmpty() ? "" : "The captured simulation state identifies plot "
                    + plot + (crop.isEmpty() ? "" : " with crop " + crop) + ". ") + response;
        }
        if (image != null && sources.isEmpty()) response += "\n\nNo retrieved reference was used.";
        if (!sources.isEmpty()) response += "\n\n" + (fallbackReason == null ? "Sources" : "Related reading") + "\n"
                + com.agriquest.agriquest_backend.rag.KnowledgeBase.references(sources);

        AiChatLog log = AiChatLog.builder()
                .user(user)
                .roleContext(roleContext)
                .query(query)
                .response(response)
                .build();

        AiChatLog saved = chatLogRepo.save(log);
        saved.setFallbackReason(fallbackReason);
        return new AiChatResponse(saved,guidance,choices);
    }

    public boolean rate(Long userId,Long id,boolean helpful) {
        return chatLogRepo.rate(id,userId,helpful)==1;
    }

    public List<AiChatLog> getChatHistory(Long userId) {
        return chatLogRepo.findTop20ByUserIdOrderByCreatedAtDesc(userId);
    }

}
