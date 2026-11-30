package com.solarneighbors.meters;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/** Small HTTP endpoint for debugging/demo only (the real API of this service is gRPC). */
@RestController
public class MeterDebugController {

    private final MeterReadingRepository repository;

    public MeterDebugController(MeterReadingRepository repository) {
        this.repository = repository;
    }

    @GetMapping("/debug/meters/{meterId}/readings")
    public List<MeterReadingEntity> lastReadings(@PathVariable String meterId) {
        return repository.findTop50ByMeterIdOrderByReadingTimeDesc(meterId);
    }
}
