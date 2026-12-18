package com.foodbridge.reporting;

import java.time.Instant;
import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(
    name = "daily_food_need_reports",
    uniqueConstraints = @UniqueConstraint(
        name = "uq_daily_food_need_org_date",
        columnNames = {"organization_id", "report_date"}
    ),
    indexes = @Index(
        name = "idx_daily_food_need_date_district",
        columnList = "report_date, district"
    )
)
public class DailyFoodNeedReport {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "organization_id", nullable = false)
    private Long organizationId;

    @Column(name = "submitted_by_user_id", nullable = false)
    private Long submittedByUserId;

    @Column(nullable = false, length = 80)
    private String district;

    @Column(name = "required_meals", nullable = false)
    private int requiredMeals;

    @Column(name = "report_date", nullable = false)
    private LocalDate reportDate;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected DailyFoodNeedReport() {}

    public DailyFoodNeedReport(
        Long organizationId,
        Long submittedByUserId,
        String district,
        int requiredMeals,
        LocalDate reportDate,
        Instant now
    ) {
        this.organizationId = organizationId;
        this.submittedByUserId = submittedByUserId;
        this.district = district;
        this.requiredMeals = requiredMeals;
        this.reportDate = reportDate;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public void update(String district, int requiredMeals, Long submittedByUserId, Instant now) {
        this.district = district;
        this.requiredMeals = requiredMeals;
        this.submittedByUserId = submittedByUserId;
        this.updatedAt = now;
    }

    public Long getId() { return id; }
    public Long getOrganizationId() { return organizationId; }
    public Long getSubmittedByUserId() { return submittedByUserId; }
    public String getDistrict() { return district; }
    public int getRequiredMeals() { return requiredMeals; }
    public LocalDate getReportDate() { return reportDate; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
