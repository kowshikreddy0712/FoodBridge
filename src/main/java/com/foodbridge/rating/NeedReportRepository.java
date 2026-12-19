package com.foodbridge.rating;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface NeedReportRepository extends JpaRepository<NeedReportEntity, Long> {
    List<NeedReportEntity> findAllByOrderByCreatedAtDesc();
}
