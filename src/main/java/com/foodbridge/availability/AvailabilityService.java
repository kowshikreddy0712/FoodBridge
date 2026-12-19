package com.foodbridge.availability;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.foodbridge.auth.AuthenticatedUser;
import com.foodbridge.auth.UserRole;
import com.foodbridge.common.api.ApiException;
import com.foodbridge.organization.OrganizationEntity;
import com.foodbridge.organization.OrganizationPolicy;
import com.foodbridge.organization.OrganizationType;
import com.foodbridge.pickup.VolunteerProfileController;
import com.foodbridge.pickup.VolunteerProfileEntity;
import com.foodbridge.pickup.VolunteerProfileRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AvailabilityService {
    private final OrganizationReceivingWindowRepository windowRepository;
    private final OrganizationAvailabilityOverrideRepository overrideRepository;
    private final VolunteerShiftRepository shiftRepository;
    private final VolunteerProfileRepository volunteerProfileRepository;
    private final VolunteerProfileController volunteerProfileController;
    private final OrganizationPolicy organizationPolicy;
    private final Clock clock;

    @Transactional(readOnly = true)
    public OrganizationAvailabilityDto getMyAvailability(AuthenticatedUser user) {
        OrganizationEntity org = organizationPolicy.requireUserOrganization(user.userId(), null);
        return new OrganizationAvailabilityDto(
            org.getId(),
            windowRepository.findByOrgIdOrderByDayOfWeekAsc(org.getId()),
            overrideRepository.findByOrgIdOrderByOverrideDateAsc(org.getId())
        );
    }

    @Transactional
    public OrganizationAvailabilityDto putMyAvailability(AuthenticatedUser user, List<ReceivingWindowInput> inputs) {
        OrganizationEntity org = organizationPolicy.requireUserOrganization(user.userId(), null);
        Instant now = clock.instant();
        windowRepository.deleteByOrgId(org.getId());
        windowRepository.flush();

        for (ReceivingWindowInput in : inputs) {
            OrganizationReceivingWindowEntity w = new OrganizationReceivingWindowEntity();
            w.setOrgId(org.getId());
            w.setDayOfWeek(in.dayOfWeek());
            w.setOpenTime(in.openTime());
            w.setCloseTime(in.closeTime());
            w.setClosesNextDay(Boolean.TRUE.equals(in.closesNextDay()) || in.closeTime().isBefore(in.openTime()));
            w.setNightReceivingAvailable(Boolean.TRUE.equals(in.nightReceivingAvailable()));
            w.setMaxReceivingCapacity(in.maxReceivingCapacity() != null ? in.maxReceivingCapacity() : new BigDecimal("100.000"));
            w.setAvailableCapacity(in.availableCapacity() != null ? in.availableCapacity() : w.getMaxReceivingCapacity());
            w.setCapacityUnit(in.capacityUnit() != null ? in.capacityUnit().toUpperCase() : "PORTION");
            w.setAcceptedCategories(in.acceptedCategories());
            w.setDietaryRestrictions(in.dietaryRestrictions());
            w.setImmediateDistribution(in.immediateDistribution() == null || in.immediateDistribution());
            w.setStorageCapabilities(in.storageCapabilities());
            w.setLastConfirmedAt(now);
            w.setCreatedAt(now);
            w.setUpdatedAt(now);
            windowRepository.save(w);
        }
        return getMyAvailability(user);
    }

    @Transactional
    public OrganizationAvailabilityOverrideEntity addOverride(AuthenticatedUser user, AvailabilityOverrideInput input) {
        OrganizationEntity org = organizationPolicy.requireUserOrganization(user.userId(), null);
        OrganizationAvailabilityOverrideEntity ov = overrideRepository
            .findByOrgIdAndOverrideDate(org.getId(), input.overrideDate())
            .orElseGet(OrganizationAvailabilityOverrideEntity::new);
        ov.setOrgId(org.getId());
        ov.setOverrideDate(input.overrideDate());
        ov.setClosed(input.closed());
        ov.setOpenTime(input.openTime());
        ov.setCloseTime(input.closeTime());
        ov.setClosesNextDay(Boolean.TRUE.equals(input.closesNextDay()));
        ov.setReason(input.reason());
        if (ov.getCreatedAt() == null) {
            ov.setCreatedAt(clock.instant());
        }
        return overrideRepository.save(ov);
    }

    @Transactional(readOnly = true)
    public List<VolunteerShiftEntity> getMyShifts(AuthenticatedUser user) {
        if (user.role() != UserRole.VOLUNTEER) {
            throw ApiException.forbidden("VOLUNTEER_REQUIRED", "Only volunteers can view shifts");
        }
        return shiftRepository.findByUserIdOrderByShiftStartAsc(user.userId());
    }

    @Transactional
    public VolunteerShiftEntity createShift(AuthenticatedUser user, CreateShiftInput input) {
        if (user.role() != UserRole.VOLUNTEER) {
            throw ApiException.forbidden("VOLUNTEER_REQUIRED", "Only volunteers can create shifts");
        }
        if (!input.shiftEnd().isAfter(input.shiftStart())) {
            throw ApiException.unprocessable("INVALID_SHIFT_RANGE", "Shift end must be after shift start");
        }
        Instant now = clock.instant();
        VolunteerShiftEntity shift = new VolunteerShiftEntity();
        shift.setUserId(user.userId());
        shift.setShiftStart(input.shiftStart());
        shift.setShiftEnd(input.shiftEnd());
        shift.setNightRescue(Boolean.TRUE.equals(input.nightRescue()));
        shift.setServiceArea(input.serviceArea());
        shift.setMaxCapacityKg(input.maxCapacityKg() != null ? input.maxCapacityKg() : new BigDecimal("25.00"));
        shift.setStatus("ACTIVE");
        shift.setCreatedAt(now);
        shift.setUpdatedAt(now);
        return shiftRepository.save(shift);
    }

    @Transactional
    public VolunteerProfileEntity updateVolunteerAvailability(AuthenticatedUser user, boolean availableForSourcing,
                                                              boolean nightRescueAvailable) {
        if (user.role() != UserRole.VOLUNTEER) {
            throw ApiException.forbidden("VOLUNTEER_REQUIRED", "Only volunteers can update availability");
        }
        VolunteerProfileEntity profile = volunteerProfileController.getOrCreateProfile(user.userId());
        profile.setAvailableForSourcing(availableForSourcing);
        profile.setNightRescueAvailable(nightRescueAvailable);
        profile.setUpdatedAt(clock.instant());
        return volunteerProfileRepository.save(profile);
    }

    /**
     * Checks whether a recipient organization is open at the given UTC instant,
     * supporting temporary overrides and overnight receiving windows that cross midnight.
     */
    @Transactional(readOnly = true)
    public WindowCheckResult evaluateOrganizationAvailability(Long orgId, Instant at) {
        ZonedDateTime zdt = at.atZone(ZoneOffset.UTC);
        LocalDate date = zdt.toLocalDate();
        LocalTime time = zdt.toLocalTime();
        int dow = zdt.getDayOfWeek().getValue();

        OrganizationAvailabilityOverrideEntity todayOverride =
            overrideRepository.findByOrgIdAndOverrideDate(orgId, date).orElse(null);
        List<OrganizationReceivingWindowEntity> windows = windowRepository.findByOrgIdOrderByDayOfWeekAsc(orgId);
        return evaluateAvailability(todayOverride, windows, date, time, dow);
    }

    /**
     * Evaluates availability for many organizations with a constant number of queries
     * (one for overrides and one for receiving windows) instead of two per organization.
     */
    @Transactional(readOnly = true)
    public Map<Long, WindowCheckResult> evaluateOrganizationAvailabilityBatch(Collection<Long> orgIds, Instant at) {
        if (orgIds == null || orgIds.isEmpty()) {
            return Map.of();
        }
        ZonedDateTime zdt = at.atZone(ZoneOffset.UTC);
        LocalDate date = zdt.toLocalDate();
        LocalTime time = zdt.toLocalTime();
        int dow = zdt.getDayOfWeek().getValue();

        Map<Long, OrganizationAvailabilityOverrideEntity> overridesByOrg = overrideRepository
            .findByOrgIdInAndOverrideDate(orgIds, date).stream()
            .collect(Collectors.toMap(OrganizationAvailabilityOverrideEntity::getOrgId,
                Function.identity(), (a, b) -> a));
        Map<Long, List<OrganizationReceivingWindowEntity>> windowsByOrg = windowRepository
            .findByOrgIdInOrderByDayOfWeekAsc(orgIds).stream()
            .collect(Collectors.groupingBy(OrganizationReceivingWindowEntity::getOrgId));

        Map<Long, WindowCheckResult> results = new HashMap<>();
        for (Long orgId : orgIds) {
            results.put(orgId, evaluateAvailability(
                overridesByOrg.get(orgId),
                windowsByOrg.getOrDefault(orgId, List.of()),
                date, time, dow));
        }
        return results;
    }

    private WindowCheckResult evaluateAvailability(OrganizationAvailabilityOverrideEntity todayOverride,
                                                   List<OrganizationReceivingWindowEntity> windows,
                                                   LocalDate date, LocalTime time, int dow) {
        if (todayOverride != null) {
            if (todayOverride.isClosed()) {
                return new WindowCheckResult(false,
                    "Organization has a temporary closure override on " + date, null);
            }
            if (todayOverride.getOpenTime() != null && todayOverride.getCloseTime() != null) {
                boolean open = matchesWindow(time, todayOverride.getOpenTime(), todayOverride.getCloseTime(),
                    todayOverride.isClosesNextDay());
                return new WindowCheckResult(open, open ? "Open (override)" : "Outside override hours", null);
            }
        }

        if (windows.isEmpty()) {
            // No schedule configured yet -> default daytime 08:00-21:00 UTC
            boolean daytime = !time.isBefore(LocalTime.of(8, 0)) && !time.isAfter(LocalTime.of(21, 0));
            return new WindowCheckResult(daytime,
                daytime ? "Default daytime hours (08:00-21:00 UTC)" : "Closed outside default daytime hours (no night window configured)",
                null);
        }

        // Check today's window
        Optional<OrganizationReceivingWindowEntity> todayWin = windows.stream()
            .filter(w -> w.getDayOfWeek() == dow).findFirst();
        if (todayWin.isPresent()) {
            OrganizationReceivingWindowEntity w = todayWin.get();
            if (!w.isClosesNextDay()) {
                if (!time.isBefore(w.getOpenTime()) && !time.isAfter(w.getCloseTime())) {
                    return new WindowCheckResult(true, "Open in receiving window", w);
                }
            } else if (!time.isBefore(w.getOpenTime())) {
                return new WindowCheckResult(true, "Open in overnight receiving window", w);
            }
        }

        // Check yesterday's overnight spillover
        int prevDow = dow == 1 ? 7 : dow - 1;
        Optional<OrganizationReceivingWindowEntity> prevWin = windows.stream()
            .filter(w -> w.getDayOfWeek() == prevDow && w.isClosesNextDay()).findFirst();
        if (prevWin.isPresent() && !time.isAfter(prevWin.get().getCloseTime())) {
            return new WindowCheckResult(true, "Open in overnight spillover window", prevWin.get());
        }

        return new WindowCheckResult(false, "Closed at expected delivery time (" + time + " UTC)", todayWin.orElse(null));
    }

    private boolean matchesWindow(LocalTime time, LocalTime open, LocalTime close, boolean crossesMidnight) {
        if (!crossesMidnight) {
            return !time.isBefore(open) && !time.isAfter(close);
        }
        return !time.isBefore(open) || !time.isAfter(close);
    }

    public record OrganizationAvailabilityDto(
        Long orgId,
        List<OrganizationReceivingWindowEntity> windows,
        List<OrganizationAvailabilityOverrideEntity> overrides
    ) {}

    public record ReceivingWindowInput(
        int dayOfWeek,
        LocalTime openTime,
        LocalTime closeTime,
        Boolean closesNextDay,
        Boolean nightReceivingAvailable,
        BigDecimal maxReceivingCapacity,
        BigDecimal availableCapacity,
        String capacityUnit,
        String acceptedCategories,
        String dietaryRestrictions,
        Boolean immediateDistribution,
        String storageCapabilities
    ) {}

    public record AvailabilityOverrideInput(
        LocalDate overrideDate,
        boolean closed,
        LocalTime openTime,
        LocalTime closeTime,
        Boolean closesNextDay,
        String reason
    ) {}

    public record CreateShiftInput(
        Instant shiftStart,
        Instant shiftEnd,
        Boolean nightRescue,
        String serviceArea,
        BigDecimal maxCapacityKg
    ) {}

    public record WindowCheckResult(
        boolean open,
        String reason,
        OrganizationReceivingWindowEntity window
    ) {}
}
