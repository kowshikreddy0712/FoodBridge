package com.foodbridge.common.area;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface AreaRepository extends JpaRepository<AreaEntity, Long> {
    List<AreaEntity> findAllByOrderByNameAsc();
    Optional<AreaEntity> findFirstByNameIgnoreCase(String name);
}
