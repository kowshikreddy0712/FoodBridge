package com.foodbridge.reporting;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface DailyFoodNeedReportRepository extends JpaRepository<DailyFoodNeedReport, Long> {
    List<DailyFoodNeedReport> findByReportDate(LocalDate reportDate);

    Optional<DailyFoodNeedReport> findByOrganizationIdAndReportDate(Long organizationId, LocalDate reportDate);
}
