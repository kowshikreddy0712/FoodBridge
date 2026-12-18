package com.foodbridge.common.location;

import java.util.List;

public final class AndhraPradeshDistricts {
    private static final List<District> ALL = List.of(
        new District("Alluri Sitharama Raju", 17.57, 82.99),
        new District("Anakapalli", 17.69, 83.00),
        new District("Anantapuramu", 14.68, 77.60),
        new District("Annamayya", 14.03, 78.75),
        new District("Bapatla", 15.90, 80.47),
        new District("Chittoor", 13.22, 79.10),
        new District("Dr. B.R. Ambedkar Konaseema", 16.56, 82.00),
        new District("East Godavari", 17.00, 81.78),
        new District("Eluru", 16.71, 81.10),
        new District("Guntur", 16.31, 80.44),
        new District("Kakinada", 16.99, 82.25),
        new District("Krishna", 16.18, 81.14),
        new District("Kurnool", 15.83, 78.04),
        new District("Parvathipuram Manyam", 18.77, 83.43),
        new District("NTR", 16.51, 80.65),
        new District("Nandyal", 15.48, 78.48),
        new District("Palnadu", 16.49, 80.05),
        new District("Prakasam", 15.51, 80.05),
        new District("Sri Potti Sriramulu Nellore", 14.44, 79.99),
        new District("Sri Sathya Sai", 14.20, 77.60),
        new District("Srikakulam", 18.29, 83.89),
        new District("Tirupati", 13.63, 79.42),
        new District("Visakhapatnam", 17.69, 83.22),
        new District("Vizianagaram", 18.11, 83.41),
        new District("West Godavari", 16.54, 81.52),
        new District("YSR Kadapa", 14.47, 78.82)
    );

    private AndhraPradeshDistricts() {}

    public static List<District> all() {
        return ALL;
    }

    public static boolean contains(String name) {
        return ALL.stream().anyMatch(district -> district.name().equals(name));
    }

    public record District(String name, double latitude, double longitude) {}
}
