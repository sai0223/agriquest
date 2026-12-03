package com.agriquest.agriquest_backend.controller;

import com.agriquest.agriquest_backend.entity.*;
import com.agriquest.agriquest_backend.security.AuthenticatedUser;
import com.agriquest.agriquest_backend.service.LearningService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/learning")
@RequiredArgsConstructor
public class LearningController {

    private final LearningService learningService;

    public record QuizSubmitRequest(@NotNull Map<String, String> answers) {}

    @GetMapping("/topics")
    public ResponseEntity<List<LearningTopic>> getAllTopics(
            @RequestParam(required = false) String category) {
        if (category != null) return ResponseEntity.ok(learningService.getTopicsByCategory(category));
        return ResponseEntity.ok(learningService.getAllTopics());
    }

    @GetMapping("/topics/{id}")
    public ResponseEntity<LearningTopic> getTopic(@PathVariable Long id) {
        return ResponseEntity.ok(learningService.getTopic(id));
    }

    @GetMapping("/topics/{id}/quizzes")
    public ResponseEntity<List<Quiz>> getTopicQuizzes(@PathVariable Long id) {
        return ResponseEntity.ok(learningService.getTopicQuizzes(id));
    }

    public record QuestionView(Long id, String questionText, List<String> options) {}

    @GetMapping("/quizzes/{quizId}/questions")
    public ResponseEntity<List<QuestionView>> getQuestions(@PathVariable Long quizId) {
        return ResponseEntity.ok(learningService.getQuizQuestions(quizId).stream()
                .map(q -> new QuestionView(q.getId(), q.getQuestionText(), q.getOptions())).toList());
    }

    @PostMapping("/quizzes/{quizId}/submit")
    public ResponseEntity<QuizAttempt> submitQuiz(
            @PathVariable Long quizId,
            @Valid @RequestBody QuizSubmitRequest req,
            @AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(learningService.submitQuiz(principal.id(), quizId, req.answers()));
    }

    @GetMapping("/attempts/mine")
    public ResponseEntity<List<QuizAttempt>> getUserAttempts(
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        return ResponseEntity.ok(learningService.getUserAttempts(principal.id()));
    }
}
