package com.civicpulse.department;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/areas")
public class AreaController {

    private final AreaRepository areaRepository;

    public AreaController(AreaRepository areaRepository) {
        this.areaRepository = areaRepository;
    }

    @GetMapping
    public List<AreaResponse> listActiveAreas() {
        return areaRepository.findByActiveTrueOrderByNameAsc()
                .stream()
                .map(AreaResponse::from)
                .toList();
    }
}
