package com.foodbridge.routing;

public interface RoutingAdapter {
    LegEstimate estimateLeg(double fromLat, double fromLng, double toLat, double toLng);

    record LegEstimate(double distanceKm, int durationMinutes, String provider, boolean estimatedOnly) {}
}
