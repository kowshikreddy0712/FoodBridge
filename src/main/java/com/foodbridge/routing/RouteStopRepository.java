package com.foodbridge.routing;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface RouteStopRepository extends JpaRepository<RouteStopEntity, Long> {
    List<RouteStopEntity> findByRoutePlanIdOrderByStopOrderAsc(Long routePlanId);
}
