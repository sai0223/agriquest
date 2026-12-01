package com.agriquest.agriquest_backend.controller;

import com.agriquest.agriquest_backend.entity.*;
import com.agriquest.agriquest_backend.security.AuthenticatedUser;
import com.agriquest.agriquest_backend.service.GamificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/gamification")
@RequiredArgsConstructor
public class GamificationController {

    private final GamificationService gamificationService;

    @GetMapping("/leaderboard")
    public ResponseEntity<List<LeaderboardUser>> getLeaderboard() {
        return ResponseEntity.ok(gamificationService.getLeaderboard().stream()
                .map(LeaderboardUser::from)
                .toList());
    }

    @GetMapping("/leaderboard/farmers")
    public ResponseEntity<List<LeaderboardUser>> getFarmerLeaderboard() {
        return ResponseEntity.ok(gamificationService.getFarmerLeaderboard().stream()
                .map(LeaderboardUser::from)
                .toList());
    }

    @GetMapping("/badges/me")
    public ResponseEntity<List<UserBadge>> getUserBadges(
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        return ResponseEntity.ok(gamificationService.getUserBadges(principal.id()));
    }

    @GetMapping("/stats/me")
    public ResponseEntity<Map<String, Object>> getUserStats(
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        return ResponseEntity.ok(gamificationService.getUserStats(principal.id()));
    }

    @PostMapping("/check-badges")
    public ResponseEntity<Void> checkBadges(@AuthenticationPrincipal AuthenticatedUser principal) {
        gamificationService.checkAndAwardBadges(principal.id());
        return ResponseEntity.ok().build();
    }

    public record LeaderboardUser(
            Long id,
            String name,
            User.Role role,
            int xp,
            int greenPoints,
            int level,
            int streakDays
    ) {
        private static LeaderboardUser from(User user) {
            return new LeaderboardUser(
                    user.getId(),
                    user.getName(),
                    user.getRole(),
                    user.getXp(),
                    user.getGreenPoints(),
                    user.getLevel(),
                    user.getStreakDays()
            );
        }
    }
}
