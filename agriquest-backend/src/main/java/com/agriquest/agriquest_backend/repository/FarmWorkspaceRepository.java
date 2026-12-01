package com.agriquest.agriquest_backend.repository;

import com.agriquest.agriquest_backend.entity.FarmWorkspace;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface FarmWorkspaceRepository extends JpaRepository<FarmWorkspace, Long> {
    Optional<FarmWorkspace> findByUserId(Long userId);
}
