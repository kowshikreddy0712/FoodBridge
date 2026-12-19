package com.foodbridge.common.config;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "foodbridge")
public class FoodBridgeProperties {
    private Jwt jwt = new Jwt();
    private Security security = new Security();
    private Workflow workflow = new Workflow();
    private Storage storage = new Storage();
    private Cors cors = new Cors();
    private Impact impact = new Impact();
    private Seed seed = new Seed();
    private Feasibility feasibility = new Feasibility();
    private Discovery discovery = new Discovery();
    private Routing routing = new Routing();

    @Getter
    @Setter
    public static class Routing {
        private String osrmBaseUrl = "https://router.project-osrm.org";
        private boolean osrmEnabled = false;
        private double averageSpeedKmh = 28.0;
        private int timeoutMs = 2000;
    }

    @Getter
    @Setter
    public static class Discovery {
        private double demandWeight = 0.50;
        private double proximityWeight = 0.30;
        private double closingTimeWeight = 0.20;
        private int minObservations = 3;
        private double maxDistanceKm = 25.0;
    }

    @Getter
    @Setter
    public static class Feasibility {
        private int planningBufferMinutes = 30;
        private int atRiskMarginMinutes = 60;
        private int pickupHandlingMinutes = 15;
        private int receivingHandlingMinutes = 15;
        private int defaultTravelMinutes = 20;
    }

    @Getter
    @Setter
    public static class Jwt {
        private String secret = "";
        private long accessTokenMinutes = 60;
        private long refreshTokenDays = 7;
    }

    @Getter
    @Setter
    public static class Security {
        private String confirmationCodeSecret = "";
        private int maxFailedLogins = 5;
        private int lockoutMinutes = 15;
        private int maxVerificationAttempts = 5;
    }

    @Getter
    @Setter
    public static class Workflow {
        private int holdWindowHours = 24;
        private int verificationWindowHours = 48;
        private String attestationVersion = "2026-v1";
    }

    @Getter
    @Setter
    public static class Storage {
        private String evidenceDir = "./data/evidence";
    }

    @Getter
    @Setter
    public static class Cors {
        private List<String> allowedOrigins = List.of("http://localhost:5173", "http://localhost:3000");
    }

    @Getter
    @Setter
    public static class Impact {
        private Map<String, Double> mealsPerUnit = new HashMap<>();
    }

    @Getter
    @Setter
    public static class Seed {
        private boolean enabled = false;
    }
}
