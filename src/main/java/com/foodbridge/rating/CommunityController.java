package com.foodbridge.rating;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.List;

import com.foodbridge.auth.AuthenticatedUser;
import com.foodbridge.common.api.ApiException;
import com.foodbridge.listing.FoodListingEntity;
import com.foodbridge.listing.FoodListingRepository;
import com.foodbridge.reservation.ReservationEntity;
import com.foodbridge.reservation.ReservationRepository;
import com.foodbridge.reservation.ReservationService;
import com.foodbridge.reservation.ReservationStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class CommunityController {
    private final RatingRepository ratingRepository;
    private final NeedReportRepository needReportRepository;
    private final ReservationRepository reservationRepository;
    private final FoodListingRepository listingRepository;
    private final ReservationService reservationService;
    private final Clock clock;

    @PostMapping("/api/ratings")
    @Transactional
    public ResponseEntity<RatingEntity> createRating(
        @AuthenticationPrincipal AuthenticatedUser user,
        @Valid @RequestBody CreateRatingRequest req) {
        ReservationEntity reservation = reservationRepository.findById(req.reservationId())
            .orElseThrow(() -> ApiException.notFound("Reservation not found"));
        FoodListingEntity listing = listingRepository.findById(reservation.getListingId())
            .orElseThrow(() -> ApiException.notFound("Reservation not found"));
        reservationService.ensureCanAccessReservation(user, reservation, listing);

        if (reservation.getStatus() != ReservationStatus.COLLECTED
            && reservation.getStatus() != ReservationStatus.VERIFIED) {
            throw ApiException.conflict("RATING_NOT_ELIGIBLE",
                "Ratings can only be submitted after collection or verification");
        }
        if (ratingRepository.existsByRaterUserIdAndReservationId(user.userId(), reservation.getId())) {
            throw ApiException.conflict("ALREADY_RATED", "You have already rated this reservation");
        }

        Long ratedOrgId = user.role().name().equals("DONOR")
            ? reservation.getRecipientOrgId() : listing.getDonorOrgId();

        RatingEntity rating = new RatingEntity();
        rating.setRaterUserId(user.userId());
        rating.setRatedOrgId(ratedOrgId);
        rating.setReservationId(reservation.getId());
        rating.setScore(req.score());
        rating.setComment(req.comment() != null ? req.comment().trim() : null);
        rating.setCreatedAt(clock.instant());
        return ResponseEntity.status(HttpStatus.CREATED).body(ratingRepository.save(rating));
    }

    @GetMapping("/api/organizations/{orgId}/ratings")
    @Transactional(readOnly = true)
    public ResponseEntity<OrgRatingSummary> getOrgRatings(@PathVariable Long orgId) {
        List<RatingEntity> list = ratingRepository.findByRatedOrgIdOrderByCreatedAtDesc(orgId);
        double avg = list.isEmpty() ? 0.0
            : list.stream().mapToInt(RatingEntity::getScore).average().orElse(0.0);
        return ResponseEntity.ok(new OrgRatingSummary(orgId, avg, list.size(), list));
    }

    @GetMapping("/api/need-reports")
    @Transactional(readOnly = true)
    public ResponseEntity<List<NeedReportEntity>> listNeedReports() {
        return ResponseEntity.ok(needReportRepository.findAllByOrderByCreatedAtDesc());
    }

    @PostMapping("/api/need-reports")
    @Transactional
    public ResponseEntity<NeedReportEntity> createNeedReport(
        @AuthenticationPrincipal AuthenticatedUser user,
        @Valid @RequestBody CreateNeedReportRequest req) {
        Instant now = clock.instant();
        NeedReportEntity report = new NeedReportEntity();
        report.setReportedByUserId(user.userId());
        report.setAreaId(req.areaId());
        report.setAreaName(req.areaName().trim());
        report.setLatitude(req.latitude());
        report.setLongitude(req.longitude());
        report.setEstimatedPeople(req.estimatedPeople());
        String foodCategory = req.foodCategory();
        report.setFoodCategory(foodCategory == null || foodCategory.isBlank()
            ? "General Food Need" : foodCategory.trim());
        report.setUrgency(req.urgency() != null ? req.urgency() : "MEDIUM");
        report.setNotes(req.notes() != null ? req.notes().trim() : null);
        report.setStatus("OPEN");
        report.setCreatedAt(now);
        report.setUpdatedAt(now);
        return ResponseEntity.status(HttpStatus.CREATED).body(needReportRepository.save(report));
    }

    @PatchMapping("/api/need-reports/{id}/address")
    @Transactional
    public ResponseEntity<NeedReportEntity> markAddressed(@PathVariable Long id) {
        NeedReportEntity report = needReportRepository.findById(id)
            .orElseThrow(() -> ApiException.notFound("Need report not found"));
        report.setStatus("ADDRESSED");
        report.setUpdatedAt(clock.instant());
        return ResponseEntity.ok(needReportRepository.save(report));
    }

    public record CreateRatingRequest(
        @NotNull Long reservationId,
        @Min(1) @Max(5) int score,
        @Size(max = 500) String comment
    ) {}

    public record OrgRatingSummary(
        Long orgId,
        double averageScore,
        int totalRatings,
        List<RatingEntity> ratings
    ) {}

    public record CreateNeedReportRequest(
        Long areaId,
        @NotBlank @Size(max = 100) String areaName,
        @NotNull BigDecimal latitude,
        @NotNull BigDecimal longitude,
        @Min(1) int estimatedPeople,
        @Size(max = 80) String foodCategory,
        String urgency,
        @Size(max = 500) String notes
    ) {}
}
