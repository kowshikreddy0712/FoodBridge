package com.foodbridge.visit;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface BusinessProspectRepository extends JpaRepository<BusinessProspectEntity, Long> {
    List<BusinessProspectEntity> findAllByOrderByCreatedAtDesc();
}
