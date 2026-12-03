package com.agriquest.agriquest_backend.service;

import java.util.List;
import org.junit.jupiter.api.Test;
import com.agriquest.agriquest_backend.repository.QuizAttemptRepository.Grade;
import tools.jackson.databind.ObjectMapper;
import static org.junit.jupiter.api.Assertions.*;

class LearnerModelTests {
    record Score(Long id,String category,int score) implements Grade {
        public Long getQuizId(){return id;}
        public String getCategory(){return category;}
        public int getScore(){return score;}
    }
    @Test void derivesLevelsFromDistinctQuizzesAndHonoursPreference() {
        var farm=new ObjectMapper().createObjectNode();
        var grades=List.<Grade>of(new Score(1L,"SOIL",90),new Score(1L,"SOIL",10),new Score(2L,"PEST",70),new Score(3L,"CLIMATE",98));
        assertEquals("BEGINNER",LearnerModel.build(List.of(),"AUTO",farm).level());
        assertEquals("INTERMEDIATE",LearnerModel.build(grades.subList(0,3),"AUTO",farm).level());
        var assessment=LearnerModel.build(grades,"AUTO",farm);
        assertEquals("ADVANCED",assessment.level());
        assertEquals("PEST",assessment.recommendationCategory());
        assertEquals(3,assessment.quizzesReviewed());
        farm.put("cropId","rice").put("soilMoisture",12);
        var chosen=LearnerModel.build(grades,"BEGINNER",farm);
        assertEquals("BEGINNER",chosen.level());
        assertEquals("IRRIGATION",chosen.recommendationCategory());
    }
}
