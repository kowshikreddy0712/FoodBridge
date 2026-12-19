package com.foodbridge.event;

import java.util.List;

import com.foodbridge.auth.AuthenticatedUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/events")
@RequiredArgsConstructor
public class EventController {
    private final EventService eventService;

    @PostMapping
    @PreAuthorize("hasRole('DONOR')")
    public ResponseEntity<EventService.EventDto> create(
        @AuthenticationPrincipal AuthenticatedUser user,
        @Valid @RequestBody EventService.CreateEventRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(eventService.create(user, request));
    }

    @GetMapping
    public ResponseEntity<List<EventService.EventDto>> list(@AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(eventService.list(user));
    }

    @GetMapping("/{id}")
    public ResponseEntity<EventService.EventDto> getById(
        @AuthenticationPrincipal AuthenticatedUser user,
        @PathVariable Long id) {
        return ResponseEntity.ok(eventService.getById(user, id));
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasRole('DONOR')")
    public ResponseEntity<EventService.EventDto> update(
        @AuthenticationPrincipal AuthenticatedUser user,
        @PathVariable Long id,
        @Valid @RequestBody EventService.UpdateEventRequest request) {
        return ResponseEntity.ok(eventService.update(user, id, request));
    }

    @PostMapping("/{id}/confirm-surplus")
    @PreAuthorize("hasRole('DONOR')")
    public ResponseEntity<EventService.EventDto> confirmSurplus(
        @AuthenticationPrincipal AuthenticatedUser user,
        @PathVariable Long id,
        @Valid @RequestBody EventService.ConfirmSurplusRequest request) {
        return ResponseEntity.ok(eventService.confirmSurplus(user, id, request));
    }

    @PostMapping("/{id}/publish-listing")
    @PreAuthorize("hasRole('DONOR')")
    public ResponseEntity<EventService.EventDto> publishListing(
        @AuthenticationPrincipal AuthenticatedUser user,
        @PathVariable Long id,
        @Valid @RequestBody EventService.PublishEventListingRequest request) {
        return ResponseEntity.ok(eventService.publishListing(user, id, request));
    }
}
