package com.agriquest.agriquest_backend.service;

import com.agriquest.agriquest_backend.entity.FarmWorkspace;
import com.agriquest.agriquest_backend.entity.User;
import com.agriquest.agriquest_backend.exception.BadRequestException;
import com.agriquest.agriquest_backend.repository.FarmWorkspaceRepository;
import com.agriquest.agriquest_backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class FarmWorkspaceService {

    private static final int SUPPORTED_VERSION = 1;

    private final FarmWorkspaceRepository workspaceRepository;
    private final UserRepository userRepository;
    private final ObjectMapper objectMapper;

    @Transactional(readOnly = true)
    public Optional<WorkspaceResponse> getWorkspace(Long userId) {
        return workspaceRepository.findByUserId(userId).map(workspace -> {
            WorkspacePayload payload = deserialize(workspace.getStateJson());
            if (payload.version() != SUPPORTED_VERSION) {
                throw new IllegalStateException("Stored farm workspace version is unsupported");
            }
            return new WorkspaceResponse(payload.version(), payload.state(), workspace.getUpdatedAt());
        });
    }

    @Transactional
    public WorkspaceResponse saveWorkspace(Long userId, int version, Map<String, Object> state) {
        if (version != SUPPORTED_VERSION) {
            throw new BadRequestException("Unsupported farm workspace version");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalStateException("Authenticated user no longer exists"));
        FarmWorkspace workspace = workspaceRepository.findByUserId(userId)
                .orElseGet(() -> {
                    FarmWorkspace newWorkspace = new FarmWorkspace();
                    newWorkspace.setUser(user);
                    return newWorkspace;
                });

        WorkspacePayload payload = new WorkspacePayload(version, state);
        workspace.setStateJson(serialize(payload));
        FarmWorkspace saved = workspaceRepository.saveAndFlush(workspace);
        return new WorkspaceResponse(version, state, saved.getUpdatedAt());
    }

    private String serialize(WorkspacePayload payload) {
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (JacksonException exception) {
            throw new IllegalStateException("Unable to serialize farm workspace", exception);
        }
    }

    private WorkspacePayload deserialize(String stateJson) {
        try {
            return objectMapper.readValue(stateJson, WorkspacePayload.class);
        } catch (JacksonException exception) {
            throw new IllegalStateException("Stored farm workspace is invalid", exception);
        }
    }

    public record WorkspacePayload(int version, Map<String, Object> state) {}

    public record WorkspaceResponse(int version, Map<String, Object> state, LocalDateTime updatedAt) {}
}
