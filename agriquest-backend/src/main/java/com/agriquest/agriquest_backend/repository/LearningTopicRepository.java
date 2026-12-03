package com.agriquest.agriquest_backend.repository;

import com.agriquest.agriquest_backend.entity.LearningTopic;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface LearningTopicRepository extends JpaRepository<LearningTopic, Long> {
    @org.springframework.data.jpa.repository.Query("select t.title from LearningTopic t where :category = 'ALL' or t.category = :category order by t.id")
    List<String> sampleTitles(String category, org.springframework.data.domain.Pageable page);

    java.util.Optional<LearningTopic> findFirstByOrderByIdAsc();
    java.util.Optional<LearningTopic> findFirstByCategoryOrderByIdAsc(String category);
    List<LearningTopic> findByCategory(String category);
    List<LearningTopic> findByDifficulty(String difficulty);
    List<LearningTopic> findByCategoryAndDifficulty(String category, String difficulty);
}
