package com.foodbridge.common.area;

import java.util.List;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/areas")
@RequiredArgsConstructor
public class AreaController {
    private final AreaRepository areaRepository;

    @GetMapping
    public ResponseEntity<List<AreaEntity>> list() {
        return ResponseEntity.ok(areaRepository.findAllByOrderByNameAsc());
    }
}
