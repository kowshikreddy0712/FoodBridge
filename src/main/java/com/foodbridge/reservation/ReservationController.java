package com.foodbridge.reservation;

import java.util.List;

import com.foodbridge.auth.AuthenticatedUser;
import com.foodbridge.reservation.dto.CreateReservationRequest;
import com.foodbridge.reservation.dto.ReservationDto;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class ReservationController {
    private final ReservationService reservationService;

    @PostMapping("/api/listings/{id}/reservations")
    @PreAuthorize("hasRole('RECIPIENT')")
    public ResponseEntity<ReservationDto> create(
        @AuthenticationPrincipal AuthenticatedUser user,
        @PathVariable Long id,
        @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
        @Valid @RequestBody CreateReservationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(reservationService.create(user, id, request, idempotencyKey));
    }

    @GetMapping("/api/reservations")
    public ResponseEntity<List<ReservationDto>> list(@AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(reservationService.list(user));
    }

    @GetMapping("/api/reservations/{id}")
    public ResponseEntity<ReservationDto> getById(
        @AuthenticationPrincipal AuthenticatedUser user,
        @PathVariable Long id) {
        return ResponseEntity.ok(reservationService.getById(user, id));
    }

    @PostMapping("/api/reservations/{id}/cancel")
    public ResponseEntity<ReservationDto> cancel(
        @AuthenticationPrincipal AuthenticatedUser user,
        @PathVariable Long id) {
        return ResponseEntity.ok(reservationService.cancel(user, id));
    }
}
