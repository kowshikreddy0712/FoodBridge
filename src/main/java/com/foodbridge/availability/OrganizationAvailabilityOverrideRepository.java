package com.foodbridge.availability;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface OrganizationAvailabilityOverrideRepository extends JpaRepository<OrganizationAvailabilityOverrideEntity, Long> {
    List<OrganizationAvailabilityOverrideEntity> findByOrgIdOrderByOverrideDateAsc(Long orgId);
    Optional<OrganizationAvailabilityOverrideEntity> findByOrgIdAndOverrideDate(Long orgId, LocalDate date);
    List<OrganizationAvailabilityOverrideEntity> findByOrgIdInAndOverrideDate(Collection<Long> orgIds, LocalDate date);
}
