package com.agriquest.agriquest_backend.controller;

import com.agriquest.agriquest_backend.security.AuthenticatedUser;
import com.agriquest.agriquest_backend.service.FarmWorkspaceService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/farm/workspace")
@RequiredArgsConstructor
public class FarmWorkspaceController {

    private final FarmWorkspaceService farmWorkspaceService;

    public record SaveWorkspaceRequest(
            @Min(1) @Max(1) int version,
            @NotNull Map<String, Object> state
    ) {}

    @GetMapping
    public ResponseEntity<FarmWorkspaceService.WorkspaceResponse> getWorkspace(
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        var workspace = farmWorkspaceService.getWorkspace(principal.id());
        return workspace
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @PutMapping
    public ResponseEntity<FarmWorkspaceService.WorkspaceResponse> saveWorkspace(
            @Valid @RequestBody SaveWorkspaceRequest request,
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        return ResponseEntity.ok(
                farmWorkspaceService.saveWorkspace(principal.id(), request.version(), request.state()));
    }
}
