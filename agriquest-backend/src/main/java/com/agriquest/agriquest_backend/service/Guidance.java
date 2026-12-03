package com.agriquest.agriquest_backend.service;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import tools.jackson.databind.JsonNode;
import java.util.Locale;

public record Guidance(String type, String target, String explanation) {
    // The model can inspect only the proposal resolved for this request.
    public record Lookup(Guidance proposal) {
        @Tool(description="Read the permitted visual guidance for this user's current page. Use its explanation. The user must accept before anything is displayed.")
        public String inspectGuidance(@ToolParam(description="The exact proposed target identifier") String target) {
            return proposal.target.equals(target) ? proposal.explanation : "Unavailable target";
        }
    }

    static boolean asksForDestination(String question) {
        return question.strip().toLowerCase(Locale.ROOT).replaceAll("[?!.]+$", "").matches(
            "(?:please )?(?:guide me(?: there| to it| where it is)?|show me(?: where(?: it is)?| that| it)?|where is (?:it|that)|take me there|అది ఎక్కడ(?: ఉంది)?|ఎక్కడ ఉందో చూపించండి|చూపించండి)");
    }

    static Guidance resolve(String question, JsonNode context, String role, java.util.function.Supplier<Long> lesson) {
        String q = question.toLowerCase(Locale.ROOT);
        if (q.matches("(?s).*(ఎక్కడ|చూప|చూపి|ఎలా|మార్గ|గైడ్|సూచించ|హైలైట్).*")) q += " guide";
        if (q.matches("(?s).*(పురోగతి|ప్రగతి|ప్రోగ్రెస్).*")) q += " progress";
        if (q.matches("(?s).*(కోత|కోయ|హార్వెస్ట్).*")) q += " harvest";
        if (q.matches("(?s).*(నాట|నాట్లు|విత్త|పంట వేయ).*")) q += " plant";
        if (q.matches("(?s).*(నీటి|నీరు|నీళ్లు|నీళ్ళు|నీటిపారుదల|ఇరిగేషన్).*")) q += " irrigate";
        if (q.matches("(?s).*(ప్లాట్|మడి|మడిని).*")) q += " plot";
        if (q.contains("పాఠ")) q += " lesson";
        if (!q.matches("(?s).*(where|show|guide|focus|highlight|tour|recommend|take me|zoom).*")) return null;
        String route = context.path("route").asString("");
        if (route.isEmpty() || context.has("snapshot")) return null;
        if ((q.contains("progress") || q.contains("dashboard") || q.matches("(?s).*\\b(xp|level)\\b.*")) && role.equals("STUDENT"))
            return route.equals("/dashboard") ? new Guidance("HIGHLIGHT_ELEMENT","progress","Your dashboard shows your level and XP here.")
                : new Guidance("NAVIGATE_TO_PAGE","dashboard","Open your student dashboard to see your level and XP.");
        if (q.contains("lesson") && role.equals("STUDENT")) {
            Long id = lesson.get();
            return id == null ? null : new Guidance("RECOMMEND_LESSON",id.toString(),"Open a published learning topic to read the lesson.");
        }
        if (!q.matches("(?s).*(plant|crop|plot|harvest|irrigat|farm).*")) return null;
        if (q.contains("harvest"))
            return new Guidance("START_GUIDED_TOUR","harvesting","Follow the highlights to the harvest option for your current farm.");
        if (q.contains("plant") && !route.equals("/farm")) return new Guidance("NAVIGATE_TO_PAGE","farm-planting","Open the Virtual Farm and start the visual planting guide.");
        if (!route.equals("/farm")) return new Guidance("NAVIGATE_TO_PAGE","farm","Open the Virtual Farm to find its controls.");
        var farm = context.path("liveFarm");
        if (!farm.path("availableActions").isArray()) return null;
        String plot = farm.path("selectedPlotId").asString("");
        if (q.contains("plot") && !q.contains("plant") && plot.matches("[A-D][1-4]"))
            return new Guidance(q.contains("focus") || q.contains("zoom") ? "FOCUS_PLOT" : "HIGHLIGHT_PLOT",plot,"Locate selected plot "+plot+" in the farm.");
        if (q.contains("plant"))
            return new Guidance("START_GUIDED_TOUR","planting","Start the visual guide to see the next available planting step on your farm.");
        String step = q.contains("irrigat") ? "IRRIGATE" : "";
        if (!step.isEmpty()) {
            boolean ready = false;
            for (var action : farm.path("availableActions")) ready |= action.asString("").equals("perform_current_step");
            if (ready && step.equals(farm.path("step").asString("")) && context.path("activity").path("panel").asString("").equals("actions"))
                return new Guidance("HIGHLIGHT_ELEMENT",step,"This is the current step for plot "+plot+". Use the button yourself when ready.");
            return new Guidance("HIGHLIGHT_ELEMENT","actions","Open Actions to inspect the selected crop's workflow. The "+step.toLowerCase(Locale.ROOT)+" button appears only at its applicable step.");
        }
        return null;
    }
}
