package com.agriquest.agriquest_backend.service;

import com.agriquest.agriquest_backend.repository.QuizAttemptRepository.Grade;
import java.util.*;
import tools.jackson.databind.JsonNode;

final class LearnerModel {
    record Profile(String level, String recommendationCategory, int quizzesReviewed) {}

    static Profile build(List<Grade> grades,String preference,JsonNode farm) {
        // The query returns newest submissions first. Count each quiz once.
        Set<Long> seen=new HashSet<>();
        Map<String,IntSummaryStatistics> byCategory=new TreeMap<>();
        IntSummaryStatistics overall=new IntSummaryStatistics();
        for (Grade grade : grades) {
            if (!seen.add(grade.getQuizId())) continue;
            overall.accept(grade.getScore());
            byCategory.computeIfAbsent(grade.getCategory(), k->new IntSummaryStatistics()).accept(grade.getScore());
        }
        String level="BEGINNER";
        if (seen.size()>=2 && overall.getAverage()>=65) level="INTERMEDIATE";
        if (seen.size()>=3 && overall.getAverage()>=85) level="ADVANCED";
        if (!"AUTO".equals(preference)) level=preference;
        String category=byCategory.entrySet().stream().filter(e->e.getValue().getAverage()<75)
                .min(Comparator.comparingDouble(e->e.getValue().getAverage())).map(Map.Entry::getKey).orElse("");
        if (farm.has("cropId") && ((farm.path("stepNeedsBorewell").asBoolean(false) && !farm.path("borewellActive").asBoolean(true))
                || farm.path("soilMoisture").asInt(100)<15)) category="IRRIGATION";
        return new Profile(level,category,seen.size());
    }
}
