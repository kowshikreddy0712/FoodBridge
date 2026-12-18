package com.foodbridge.feedback;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface FoodFeedbackRepository extends JpaRepository<FoodFeedback, Long> {
    List<FoodFeedback> findByListingId(Long listingId);
}
