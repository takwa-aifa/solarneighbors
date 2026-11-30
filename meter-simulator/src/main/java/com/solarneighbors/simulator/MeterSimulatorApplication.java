package com.solarneighbors.simulator;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class MeterSimulatorApplication {
    public static void main(String[] args) {
        SpringApplication.run(MeterSimulatorApplication.class, args);
    }
}
