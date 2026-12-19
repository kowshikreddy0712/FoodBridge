package com.foodbridge.routing;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.foodbridge.common.config.FoodBridgeProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class OsrmRoutingAdapter implements RoutingAdapter {
    private final FoodBridgeProperties properties;
    private final ObjectMapper objectMapper;

    @Override
    public LegEstimate estimateLeg(double fromLat, double fromLng, double toLat, double toLng) {
        if (properties.getRouting().isOsrmEnabled()) {
            try {
                String url = String.format("%s/route/v1/driving/%f,%f;%f,%f?overview=false",
                    properties.getRouting().getOsrmBaseUrl(), fromLng, fromLat, toLng, toLat);
                HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofMillis(properties.getRouting().getTimeoutMs()))
                    .build();
                HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofMillis(properties.getRouting().getTimeoutMs()))
                    .GET()
                    .build();
                HttpResponse<String> resp = client.send(req, HttpResponse.BodyHandlers.ofString());
                if (resp.statusCode() == 200) {
                    JsonNode root = objectMapper.readTree(resp.body());
                    JsonNode route = root.path("routes").path(0);
                    if (!route.isMissingNode()) {
                        double km = Math.round((route.path("distance").asDouble() / 1000.0) * 100.0) / 100.0;
                        int mins = Math.max(1, (int) Math.round(route.path("duration").asDouble() / 60.0));
                        return new LegEstimate(km, mins, "OSRM", false);
                    }
                }
            } catch (Exception ex) {
                log.debug("OSRM unavailable, falling back to straight-line estimate: {}", ex.getMessage());
            }
        }
        return straightLineFallback(fromLat, fromLng, toLat, toLng);
    }

    public LegEstimate straightLineFallback(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double h = Math.sin(dLat / 2) * Math.sin(dLat / 2)
            + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
            * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double km = 6371.0 * 2 * Math.atan2(Math.sqrt(h), Math.sqrt(1 - h));
        km = Math.round(km * 100.0) / 100.0;
        double speed = Math.max(5.0, properties.getRouting().getAverageSpeedKmh());
        int mins = Math.max(3, (int) Math.round((km / speed) * 60.0));
        return new LegEstimate(km, mins, "STRAIGHT_LINE_FALLBACK", true);
    }
}
