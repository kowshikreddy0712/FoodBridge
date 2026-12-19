package com.foodbridge.feedback;

import com.foodbridge.auth.AuthenticatedUser;
import com.foodbridge.feedback.dto.FeedbackRequest;
import com.foodbridge.feedback.dto.FeedbackResponse;
import com.foodbridge.feedback.dto.PublicFeedbackResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/feedback")
@RequiredArgsConstructor
@Validated
@Tag(name = "NGO Feedback", description = "Approved NGO recipient feedback and public homepage testimonials")
public class NgoFeedbackController {
    private final NgoFeedbackService feedbackService;

    @PostMapping
    @PreAuthorize("hasRole('RECIPIENT')")
    @Operation(summary = "Submit feedback for the authenticated NGO organization")
    public ResponseEntity<FeedbackResponse> submit(
        @AuthenticationPrincipal AuthenticatedUser user,
        @Valid @RequestBody FeedbackRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(feedbackService.submit(user, request));
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('RECIPIENT')")
    @Operation(summary = "Retrieve the authenticated NGO organization's feedback")
    public ResponseEntity<FeedbackResponse> getMine(@AuthenticationPrincipal AuthenticatedUser user) {
        return feedbackService.getMine(user)
            .map(ResponseEntity::ok)
            .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PutMapping("/me")
    @PreAuthorize("hasRole('RECIPIENT')")
    @Operation(summary = "Update the authenticated NGO organization's feedback")
    public FeedbackResponse updateMine(
        @AuthenticationPrincipal AuthenticatedUser user,
        @Valid @RequestBody FeedbackRequest request
    ) {
        return feedbackService.updateMine(user, request);
    }

    @DeleteMapping("/me")
    @PreAuthorize("hasRole('RECIPIENT')")
    @Operation(summary = "Delete the authenticated NGO organization's feedback")
    public ResponseEntity<Void> deleteMine(@AuthenticationPrincipal AuthenticatedUser user) {
        feedbackService.deleteMine(user);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/public")
    @Operation(summary = "List public testimonials from approved consenting NGO organizations")
    public Page<PublicFeedbackResponse> listPublic(
        @RequestParam(defaultValue = "0") @Min(0) int page,
        @RequestParam(defaultValue = "12") @Min(1) @Max(50) int size
    ) {
        return feedbackService.listPublic(page, size);
    }
}
