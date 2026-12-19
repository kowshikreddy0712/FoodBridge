package com.foodbridge.organization;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface OrganizationMemberRepository extends JpaRepository<OrganizationMemberEntity, OrganizationMemberId> {
    List<OrganizationMemberEntity> findByIdUserId(Long userId);
    Optional<OrganizationMemberEntity> findFirstByIdUserId(Long userId);
    List<OrganizationMemberEntity> findByIdOrgId(Long orgId);
    List<OrganizationMemberEntity> findByIdOrgIdIn(Collection<Long> orgIds);
    boolean existsByIdOrgIdAndIdUserId(Long orgId, Long userId);
}
