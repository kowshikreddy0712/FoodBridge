package com.foodbridge.traceability;

import java.util.Map;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class FoodPassportController {
    private final FoodPassportService passportService;

    @GetMapping("/api/listings/{id}/passport")
    public ResponseEntity<Map<String, String>> getOrCreateForListing(@PathVariable Long id) {
        String ref = passportService.ensureListingPassportRef(id);
        return ResponseEntity.ok(Map.of(
            "reference", ref,
            "passportPath", "/passport/" + ref,
            "qrEndpoint", "/api/food-passports/" + ref + "/qr"
        ));
    }

    @GetMapping("/api/food-passports/{reference}")
    public ResponseEntity<FoodPassportService.FoodPassportDto> getPassport(@PathVariable String reference) {
        return ResponseEntity.ok(passportService.getByReference(reference));
    }

    @GetMapping(value = "/api/food-passports/{reference}/qr", produces = "image/svg+xml")
    public ResponseEntity<String> getPassportQr(@PathVariable String reference) {
        passportService.getByReference(reference);
        String svg = QrSvgGenerator.toSvg("/passport/" + reference);
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_TYPE, "image/svg+xml; charset=utf-8")
            .header(HttpHeaders.CACHE_CONTROL, "public, max-age=300")
            .body(svg);
    }
}
