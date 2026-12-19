package com.foodbridge.pickup;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface CustodyTransferRepository extends JpaRepository<CustodyTransferEntity, Long> {
    List<CustodyTransferEntity> findByPickupIdOrderByTransferredAtAsc(Long pickupId);
}
