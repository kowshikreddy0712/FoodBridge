package com.foodbridge.organization;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "organizations")
public class Organization {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private OrganizationType type;

    @Enumerated(EnumType.STRING)
    @Column(name = "verification_status", nullable = false, length = 20)
    private VerificationStatus verificationStatus = VerificationStatus.PENDING;

    @Column(name = "service_area", length = 120)
    private String serviceArea;

    @Column(name = "contact_info", length = 255)
    private String contactInfo;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Organization() {}

    public Organization(String name, OrganizationType type, String serviceArea, String contactInfo, Instant now) {
        this.name = name;
        this.type = type;
        this.verificationStatus = VerificationStatus.PENDING;
        this.serviceArea = serviceArea;
        this.contactInfo = contactInfo;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public boolean isApproved() {
        return verificationStatus == VerificationStatus.APPROVED;
    }

    public void updateVerification(VerificationStatus newStatus, Instant now) {
        this.verificationStatus = newStatus;
        this.updatedAt = now;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public OrganizationType getType() { return type; }
    public VerificationStatus getVerificationStatus() { return verificationStatus; }
    public String getServiceArea() { return serviceArea; }
    public String getContactInfo() { return contactInfo; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
