package com.foodbridge.availability;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface OrganizationReceivingWindowRepository extends JpaRepository<OrganizationReceivingWindowEntity, Long> {
    List<OrganizationReceivingWindowEntity> findByOrgIdOrderByDayOfWeekAsc(Long orgId);
    List<OrganizationReceivingWindowEntity> findByOrgIdInOrderByDayOfWeekAsc(Collection<Long> orgIds);
    Optional<OrganizationReceivingWindowEntity> findByOrgIdAndDayOfWeek(Long orgId, int dayOfWeek);
    void deleteByOrgId(Long orgId);
}
