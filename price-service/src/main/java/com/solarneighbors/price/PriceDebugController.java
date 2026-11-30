package com.solarneighbors.price;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** HTTP endpoint for debugging/demo only (the real API of this service is gRPC). */
@RestController
public class PriceDebugController {

    private final PriceRecordRepository repository;

    public PriceDebugController(PriceRecordRepository repository) {
        this.repository = repository;
    }

    @GetMapping("/debug/prices/history")
    public List<PriceRecord> history() {
        return repository.findTop30ByOrderByComputedAtDesc();
    }
}
