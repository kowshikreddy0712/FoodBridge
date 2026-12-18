package com.foodbridge.listing;

import java.math.BigDecimal;

public interface DistrictFoodSupply {
    String getPickupDistrict();
    Long getActiveListings();
    BigDecimal getAvailablePortions();
}
