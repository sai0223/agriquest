package com.agriquest.agriquest_backend.service;

import com.agriquest.agriquest_backend.entity.User;
import com.agriquest.agriquest_backend.exception.BadRequestException;
import com.agriquest.agriquest_backend.repository.LearningTopicRepository;
import com.agriquest.agriquest_backend.repository.QuizAttemptRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.JsonNodeFactory;

import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class TutorContextBuilder {
    private final QuizAttemptRepository attempts;
    private final LearningTopicRepository topics;

    private static final Map<String,String> PAGES = Map.ofEntries(
        Map.entry("/", "AgriQuest home: explore learning and farming modules."),
        Map.entry("/dashboard", "Student dashboard: review XP, level, green points, badges and learning shortcuts."),
        Map.entry("/teacher/dashboard", "Teacher dashboard: student dashboard view with stats and badges."),
        Map.entry("/farmer/dashboard", "Farmer dashboard: farming progress, diary entries and shortcuts."),
        Map.entry("/farm", "Virtual Farm: choose a crop, click an empty plot to plant, inspect plots, open Actions or adjust the borewell. Expected Yield sums each planted crop's base yield scaled by health and soil quality, rounded per plot. Only WAIT steps advance automatically; speed and health scale their progress, fertilizer gives a bonus, and a water-dependent step stalls when the borewell is off. Total harvested counts yield units."),
        Map.entry("/learn", "Learning Modules: filter topics by category and open lessons and quizzes."),
        Map.entry("/learn/:id", "Learning topic: read notes, open a quiz, choose responses, submit and review the score."),
        Map.entry("/mini-games", "Mini-Games: match crops to seasons, identify pests, or play the carbon footprint quiz."),
        Map.entry("/community", "Community: browse and filter posts, ask a question or open a discussion."),
        Map.entry("/community/:id", "Community discussion: read the question and replies, add an answer or upvote."),
        Map.entry("/diary", "Farm Diary: browse recorded crop stages and observations. Farmers can post entries."),
        Map.entry("/farmer/diary", "Farm Diary: browse entries and record crop stages and observations."),
        Map.entry("/leaderboard", "Leaderboard: switch between student XP rankings and farmer green-point rankings."),
        Map.entry("/login", "Sign in to AgriQuest."), Map.entry("/register", "Create a student or farmer account.")
    );
    private static final String STEPS = "PLOUGH PUDDLE SOW TRANSPLANT IRRIGATE FERTILIZE MAINTAIN_WATER DRAIN MULCH INSTALL_DRIP STAKE RIDGE HILL_UP PESTICIDE DEEP_TILL VINE_KILL HARVEST WAIT";
    private static final String CROPS = "rice wheat corn tomato cotton potato";
    private static final String ACTIONS = "select_plot select_crop toggle_borewell adjust_growth_speed click_empty_plot_to_plant perform_current_step remove_crop";
    private static final String RECENT = STEPS + " SELECT_PLOT SELECT_CROP PLANT_CROP REMOVE_CROP TOGGLE_BOREWELL BLOCKED_STEP";

    public String build(JsonNode context, User user) {
        if (context == null || context.isNull()) return "";
        fields(context, "route capturedAt farm activity explanationLevel");
        if (context.has("explanationLevel")) choice(context.get("explanationLevel"),"AUTO BEGINNER INTERMEDIATE ADVANCED");
        String route = context.path("route").asString("");
        String page = route.replaceFirst("^/(learn|community)/[1-9][0-9]{0,15}$", "/$1/:id");
        require(PAGES.containsKey(page) && !route.contains(":"));
        require(!Set.of("/learn", "/learn/:id", "/mini-games", "/dashboard").contains(page)
                || user.getRole() == User.Role.STUDENT);
        require(!page.startsWith("/farmer/") || user.getRole() == User.Role.FARMER);
        require(!page.startsWith("/teacher/") || user.getRole() == User.Role.TEACHER);
        var data = JsonNodeFactory.instance.objectNode();
        data.put("route", route);
        data.put("pageGuide", PAGES.get(page));
        var timestamp = context.path("capturedAt");
        require(timestamp.isIntegralNumber() && timestamp.canConvertToLong());
        long now = System.currentTimeMillis();
        boolean fresh = timestamp.asLong() >= now - 120000 && timestamp.asLong() <= now + 30000;
        var farm = context.get("farm");
        if (farm != null) {
            require(page.equals("/farm"));
            validateFarm(farm);
            if (fresh) {
                var live = (tools.jackson.databind.node.ObjectNode) farm.deepCopy();
                if (live.has("selectedPlotId")) {
                    live.put("plotOccupancy", live.has("cropId") ? "crop_assigned" : "empty");
                    // Older clients include the bare-soil render stage before the first farming step.
                    if (live.has("cropId") && "EMPTY".equals(live.path("growthStage").asString("")))
                        live.remove("growthStage");
                }
                data.set("liveFarm", live);
            }
        }
        var activity = context.get("activity");
        if (activity != null) {
            validateActivity(page, activity);
            if (fresh) data.set("activity", activity);
        }
        if (!fresh) data.put("snapshot", "expired; current activity unknown");
        if (page.endsWith("/dashboard") || page.startsWith("/learn")) {
            var progress = data.putObject("authenticatedProgress");
            progress.put("level", user.getLevel());
            progress.put("xp", user.getXp());
            progress.put("greenPoints", user.getGreenPoints());
            var results = attempts.summarize(user.getId());
            progress.put("completedQuizAttempts", results.getAttempts());
            progress.put("distinctQuizzesAttempted", results.getDistinctQuizzes());
            if (results.getBest() != null) progress.put("bestQuizPercent", results.getBest());
        }
        if (page.equals("/learn/:id")) {
            topics.findById(Long.parseLong(route.substring(7))).ifPresent(topic ->
                data.put("topic", topic.getTitle().substring(0, Math.min(100, topic.getTitle().length()))));
        }
        if (page.equals("/learn") && fresh && activity != null && !activity.path("loading").asBoolean(true)) {
            String category = activity.path("category").asString("ALL");
            var titles = data.putArray("sampleTopics");
            topics.sampleTitles(category, org.springframework.data.domain.PageRequest.of(0,6))
                    .forEach(t -> titles.add(t.substring(0, Math.min(100, t.length()))));
        }
        if (user.getRole() == User.Role.STUDENT) {
            var grades=attempts.recentGrades(user.getId(),org.springframework.data.domain.PageRequest.of(0,20));
            var profile=LearnerModel.build(grades,context.path("explanationLevel").asString("AUTO"),data.path("liveFarm"));
            var info=data.putObject("tutoring");
            info.put("explanationLevel",profile.level());
            info.put("recentDistinctQuizzes",profile.quizzesReviewed());
            info.put("recommendedCategory",profile.recommendationCategory());
        }
        return data.toString();
    }

    private static void validateActivity(String page, JsonNode a) {
        String allowed = switch (page) {
            case "/farm" -> "panel";
            case "/learn" -> "category loading visibleCount";
            case "/learn/:id" -> "mode answered questions";
            case "/community" -> "category formOpen loading visibleCount";
            case "/community/:id" -> "loading visibleCount";
            case "/diary", "/farmer/diary" -> "formOpen loading visibleCount";
            case "/leaderboard" -> "tab loading visibleCount";
            case "/mini-games" -> "game";
            default -> throw invalid();
        };
        fields(a, allowed);
        for (var e : a.properties()) {
            String k = e.getKey(); var v = e.getValue();
            switch (k) {
                case "category" -> choice(v, page.equals("/learn") ? "ALL SOIL IRRIGATION CROP_SEASONS ORGANIC PEST CLIMATE" : "ALL IRRIGATION PEST SOIL HARVEST GENERAL");
                case "panel" -> choice(v, "crops actions");
                case "tab" -> choice(v, "students farmers");
                case "game" -> choice(v, "menu match pest carbon");
                case "mode" -> choice(v, "loading lesson active_quiz quiz_result");
                case "formOpen", "loading" -> require(v.isBoolean());
                default -> integer(v, 0, 1000000);
            }
        }
        require(a.path("answered").asInt(0) <= a.path("questions").asInt(0));
    }

    private static void validateFarm(JsonNode f) {
        fields(f, "workspaceStatus selectedCropId selectedPlotId cropId growthStage step stepNumber stepCount irrigationType availableActions recentActions growthSpeed borewellActive farmerBusy expectedYield harvestReady totalHarvested totalPlots plantedPlots avgMoisture avgQuality healthyCrops qualityLabel totalProfit soilMoisture soilQuality health stepProgress growthProgress needsAction stepNeedsBorewell isWatered isFertilized isPesticided sown");
        choice(f.path("workspaceStatus"), "loading load-error ready pending saving save-error");
        if (Set.of("loading","load-error").contains(f.get("workspaceStatus").asString())) require(f.size() == 1);
        for (var e : f.properties()) {
            var v = e.getValue();
            switch (e.getKey()) {
                case "workspaceStatus" -> {}
                case "selectedPlotId" -> require(v.isString() && v.asString().matches("[A-D][1-4]"));
                case "cropId", "selectedCropId" -> choice(v, CROPS);
                case "growthStage" -> choice(v, "EMPTY PLOUGHING SOWING SEEDLING GROWING FLOWERING RIPENING HARVESTABLE");
                case "step" -> choice(v, STEPS);
                case "irrigationType" -> choice(v, "flood sprinkler drip furrow rainfed");
                case "availableActions" -> choices(v, ACTIONS, 8);
                case "recentActions" -> choices(v, RECENT, 3);
                case "growthSpeed" -> require(v.isNumber() && v.asDouble() >= 1 && v.asDouble() <= 5);
                case "borewellActive","farmerBusy","needsAction","stepNeedsBorewell","isWatered","isFertilized","isPesticided","sown" -> require(v.isBoolean());
                case "qualityLabel" -> choice(v, "Excellent Good Fair Poor Depleted");
                case "totalPlots","plantedPlots","harvestReady","healthyCrops" -> integer(v,0,16);
                case "expectedYield","totalHarvested","totalProfit" -> integer(v,0,Integer.MAX_VALUE);
                default -> integer(v,0,100);
            }
        }
        require(f.path("harvestReady").asInt(0) <= f.path("plantedPlots").asInt(0)
                && f.path("plantedPlots").asInt(0) <= f.path("totalPlots").asInt(0));
        require(!f.has("cropId") || f.has("selectedPlotId"));
        require(!f.has("step") || f.has("cropId"));
        require(f.path("stepNumber").asInt(0) <= f.path("stepCount").asInt(0));
        for (String key : Set.of("health","irrigationType","stepProgress","growthProgress","sown","isFertilized","isPesticided"))
            require(!f.has(key) || f.has("cropId"));
        for (var action : f.path("availableActions")) {
            if (action.asString().equals("perform_current_step"))
                require(f.has("step") && !"WAIT".equals(f.get("step").asString()) && f.path("needsAction").asBoolean(false) && !f.path("farmerBusy").asBoolean(true)
                    && (!f.path("stepNeedsBorewell").asBoolean(true) || f.path("borewellActive").asBoolean(false)));
            if (action.asString().equals("click_empty_plot_to_plant"))
                require(f.has("selectedCropId") && f.path("plantedPlots").asInt(0) < f.path("totalPlots").asInt(0));
            if (action.asString().equals("remove_crop")) require(f.has("cropId") && !f.path("farmerBusy").asBoolean(true));
        }
    }

    private static void fields(JsonNode node, String allowed) {
        require(node.isObject() && Set.of(allowed.split(" ")).containsAll(node.propertyNames()));
    }
    private static void integer(JsonNode v, int min, int max) {
        require(v.isIntegralNumber() && v.canConvertToInt() && v.asInt() >= min && v.asInt() <= max);
    }
    private static void choices(JsonNode v, String allowed, int max) {
        require(v.isArray() && v.size() <= max);
        v.forEach(item -> choice(item, allowed));
    }
    private static void choice(JsonNode v, String allowed) {
        require(v.isString() && Set.of(allowed.split(" ")).contains(v.asString()));
    }
    private static void require(boolean valid) { if (!valid) throw invalid(); }
    private static BadRequestException invalid() { return new BadRequestException("Invalid AgriBot application context"); }
}
