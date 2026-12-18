package com.foodbridge.reporting;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;

@RestController
@RequestMapping("/api/reports/hunger-map")
public class HungerMapController {

    public record DistrictHungerData(
        String district,
        double latitude,
        double longitude,
        int activeSurplusListings,
        int verifiedMealsDelivered,
        String hungerStatus // RED (High), YELLOW (Medium), GREEN (Low)
    ) {}

    @GetMapping
    public ResponseEntity<List<DistrictHungerData>> getAndhraPradeshHungerMap() {
        List<DistrictHungerData> districts = List.of(
            new DistrictHungerData("Visakhapatnam", 17.6868, 83.2185, 14, 1250, "GREEN"),
            new DistrictHungerData("Vijayawada (NTR)", 16.5062, 80.6480, 22, 2100, "RED"),
            new DistrictHungerData("Guntur", 16.3067, 80.4365, 18, 1850, "RED"),
            new DistrictHungerData("Tirupati (Chittoor)", 13.6288, 79.4192, 8, 920, "YELLOW"),
            new DistrictHungerData("Kurnool", 15.8281, 78.0373, 5, 410, "RED"),
            new DistrictHungerData("Nellore (Sri Potti Sriramulu)", 14.4426, 79.9865, 11, 780, "YELLOW"),
            new DistrictHungerData("Rajamahendravaram (East Godavari)", 17.0005, 81.7777, 16, 1450, "YELLOW"),
            new DistrictHungerData("Kakinada", 16.9891, 82.2475, 12, 1120, "GREEN"),
            new DistrictHungerData("Anantapur", 14.6819, 77.6006, 4, 350, "RED"),
            new DistrictHungerData("Kadapa (YSR)", 14.4673, 78.8242, 6, 480, "YELLOW"),
            new DistrictHungerData("Eluru (West Godavari)", 16.7107, 81.0952, 9, 670, "GREEN"),
            new DistrictHungerData("Ongole (Prakasam)", 15.5057, 80.0499, 7, 520, "YELLOW"),
            new DistrictHungerData("Srikakulam", 18.2949, 83.8938, 4, 310, "GREEN"),
            new DistrictHungerData("Vizianagaram", 18.1124, 83.4120, 5, 390, "GREEN"),
            new DistrictHungerData("Palnadu", 16.4877, 80.0543, 8, 610, "YELLOW"),
            new DistrictHungerData("Nandyal", 15.4782, 78.4849, 3, 280, "RED"),
            new DistrictHungerData("Bapatla", 15.8953, 80.4665, 6, 450, "GREEN"),
            new DistrictHungerData("Kurnool", 15.8281, 78.0373, 5, 410, "RED"),
            new DistrictHungerData("Alluri Sitharama Raju", 17.9154, 82.6685, 2, 180, "RED")
        );
        return ResponseEntity.ok(districts);
    }
}
