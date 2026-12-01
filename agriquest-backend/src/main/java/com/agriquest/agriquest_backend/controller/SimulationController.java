package com.agriquest.agriquest_backend.controller;

import com.agriquest.agriquest_backend.entity.*;
import com.agriquest.agriquest_backend.security.AuthenticatedUser;
import com.agriquest.agriquest_backend.service.SimulationService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/simulation")
@RequiredArgsConstructor
public class SimulationController {

    private final SimulationService simulationService;

    public record StartRequest(@NotBlank String crop) {}
    public record DecideRequest(@NotBlank String choiceKey, @NotBlank String choiceValue) {}

    @PostMapping("/start")
    public ResponseEntity<FarmSimulation> start(
            @Valid @RequestBody StartRequest req,
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(simulationService.startSimulation(principal.id(), req.crop()));
    }

    @PostMapping("/{id}/decide")
    public ResponseEntity<SimulationService.DecisionResult> decide(
            @PathVariable Long id,
            @Valid @RequestBody DecideRequest req,
            @AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(simulationService.makeDecision(
                id, principal.id(), req.choiceKey(), req.choiceValue()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<FarmSimulation> getSimulation(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        return ResponseEntity.ok(simulationService.getSimulation(id, principal.id()));
    }

    @GetMapping("/{id}/history")
    public ResponseEntity<List<SimulationDecision>> getHistory(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        return ResponseEntity.ok(simulationService.getHistory(id, principal.id()));
    }

    @GetMapping("/mine")
    public ResponseEntity<List<FarmSimulation>> getUserSimulations(
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        return ResponseEntity.ok(simulationService.getUserSimulations(principal.id()));
    }

    @GetMapping("/stage-options")
    public ResponseEntity<Map<String, List<String>>> getStageOptions() {
        return ResponseEntity.ok(simulationService.getStageOptions());
    }
}
