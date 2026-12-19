package com.foodbridge.pickup;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

import com.foodbridge.auth.AuthenticatedUser;
import com.foodbridge.auth.UserEntity;
import com.foodbridge.auth.UserRepository;
import com.foodbridge.auth.UserRole;
import com.foodbridge.common.api.ApiException;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/volunteers/me/profile")
@RequiredArgsConstructor
public class VolunteerProfileController {
    private final VolunteerProfileRepository profileRepository;
    private final UserRepository userRepository;
    private final Clock clock;

    @GetMapping
    @PreAuthorize("hasRole('VOLUNTEER')")
    @Transactional
    public ResponseEntity<VolunteerProfileDto> getMyProfile(@AuthenticationPrincipal AuthenticatedUser user) {
        VolunteerProfileEntity profile = getOrCreateProfile(user.userId());
        UserEntity entity = userRepository.findById(user.userId())
            .orElseThrow(() -> ApiException.notFound("User not found"));
        return ResponseEntity.ok(toDto(profile, entity));
    }

    @PutMapping
    @PreAuthorize("hasRole('VOLUNTEER')")
    @Transactional
    public ResponseEntity<VolunteerProfileDto> updateMyProfile(
        @AuthenticationPrincipal AuthenticatedUser user,
        @jakarta.validation.Valid @RequestBody UpdateVolunteerProfileRequest request) {
        if (user.role() != UserRole.VOLUNTEER) {
            throw ApiException.forbidden("VOLUNTEER_REQUIRED", "Only volunteers can update volunteer profiles");
        }
        VolunteerProfileEntity profile = getOrCreateProfile(user.userId());
        profile.setAreaId(request.areaId());
        profile.setServiceArea(request.serviceArea() != null ? request.serviceArea().trim() : null);
        profile.setVehicleType(request.vehicleType() != null ? request.vehicleType().trim() : null);
        if (request.maxCapacityKg() != null) {
            profile.setMaxCapacityKg(request.maxCapacityKg());
        }
        if (request.availableForSourcing() != null) {
            profile.setAvailableForSourcing(request.availableForSourcing());
        }
        if (request.nightRescueAvailable() != null) {
            profile.setNightRescueAvailable(request.nightRescueAvailable());
        }
        profile.setLatitude(request.latitude());
        profile.setLongitude(request.longitude());
        profile.setUpdatedAt(clock.instant());
        profile = profileRepository.save(profile);

        UserEntity entity = userRepository.findById(user.userId()).orElseThrow();
        return ResponseEntity.ok(toDto(profile, entity));
    }

    public VolunteerProfileEntity getOrCreateProfile(Long userId) {
        return profileRepository.findById(userId).orElseGet(() -> {
            Instant now = clock.instant();
            VolunteerProfileEntity p = new VolunteerProfileEntity();
            p.setUserId(userId);
            p.setIdentityCode("FB-VOL-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
            p.setServiceArea("Downtown");
            p.setVehicleType("Car / Van");
            p.setMaxCapacityKg(new BigDecimal("35.00"));
            p.setAvailableForSourcing(true);
            p.setNightRescueAvailable(false);
            p.setCreatedAt(now);
            p.setUpdatedAt(now);
            return profileRepository.save(p);
        });
    }

    private VolunteerProfileDto toDto(VolunteerProfileEntity p, UserEntity u) {
        return new VolunteerProfileDto(
            p.getUserId(),
            u.getName(),
            u.getEmail(),
            p.getIdentityCode(),
            p.getAreaId(),
            p.getServiceArea(),
            p.getVehicleType(),
            p.getMaxCapacityKg(),
            p.isAvailableForSourcing(),
            p.isNightRescueAvailable(),
            p.getLatitude(),
            p.getLongitude(),
            p.getUpdatedAt()
        );
    }

    public record VolunteerProfileDto(
        Long userId,
        String name,
        String email,
        String identityCode,
        Long areaId,
        String serviceArea,
        String vehicleType,
        BigDecimal maxCapacityKg,
        boolean availableForSourcing,
        boolean nightRescueAvailable,
        BigDecimal latitude,
        BigDecimal longitude,
        Instant updatedAt
    ) {}

    public record UpdateVolunteerProfileRequest(
        Long areaId,
        @Size(max = 100) String serviceArea,
        @Size(max = 40) String vehicleType,
        @DecimalMin(value = "1.00") BigDecimal maxCapacityKg,
        Boolean availableForSourcing,
        Boolean nightRescueAvailable,
        BigDecimal latitude,
        BigDecimal longitude
    ) {}
}
