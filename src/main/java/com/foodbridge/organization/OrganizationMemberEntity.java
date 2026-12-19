package com.foodbridge.organization;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "organization_members")
public class OrganizationMemberEntity {
    @EmbeddedId
    private OrganizationMemberId id;

    @Enumerated(EnumType.STRING)
    @Column(name = "membership_role", nullable = false, length = 20)
    private MembershipRole membershipRole;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
}
