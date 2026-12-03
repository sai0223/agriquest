package com.agriquest.agriquest_backend.repository;

import com.agriquest.agriquest_backend.entity.AiChatLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface AiChatLogRepository extends JpaRepository<AiChatLog, Long> {
    List<AiChatLog> findByUserIdOrderByCreatedAtAsc(Long userId);
    List<AiChatLog> findTop4ByUserIdOrderByCreatedAtDescIdDesc(Long userId);

    @org.springframework.transaction.annotation.Transactional
    @org.springframework.data.jpa.repository.Modifying
    @org.springframework.data.jpa.repository.Query("update AiChatLog l set l.helpful=:helpful where l.id=:id and l.user.id=:userId")
    int rate(Long id, Long userId, boolean helpful);

    @EntityGraph(attributePaths = "user")
    List<AiChatLog> findTop20ByUserIdOrderByCreatedAtDesc(Long userId);
}
