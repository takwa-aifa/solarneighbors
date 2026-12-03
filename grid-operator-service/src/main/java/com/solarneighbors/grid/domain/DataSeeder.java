package com.solarneighbors.grid.domain;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/** Seeds the simulated grid with connection points (only on first start, H2 file is persistent). */
@Component
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);
    private final ConnectionPointRepository repository;

    public DataSeeder(ConnectionPointRepository repository) {
        this.repository = repository;
    }

    @Override
    public void run(String... args) {
        if (repository.count() > 0) {
            return;
        }
        repository.saveAll(List.of(
                new ConnectionPoint("GC-1001", "Household Ben Ali", "ACTIVE", "TUNIS-NORTH", 6.0),
                new ConnectionPoint("GC-1002", "Household Trabelsi", "ACTIVE", "TUNIS-NORTH", 9.0),
                new ConnectionPoint("GC-1003", "Household Mansour", "ACTIVE", "TUNIS-NORTH", 4.5),
                new ConnectionPoint("GC-1004", "Household Gharbi", "ACTIVE", "TUNIS-SOUTH", 12.0),
                new ConnectionPoint("GC-1005", "Household Jaziri", "ACTIVE", "TUNIS-SOUTH", 6.0),
                new ConnectionPoint("GC-2001", "Household Hammami", "SUSPENDED", "TUNIS-SOUTH", 0.0)));
        log.info("Grid Operator seeded with {} connection points", repository.count());
    }
}
