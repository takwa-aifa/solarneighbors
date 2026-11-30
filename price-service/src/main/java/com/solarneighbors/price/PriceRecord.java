package com.solarneighbors.price;

import java.time.Instant;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

/** History of computed prices. */
@Entity
public class PriceRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    public double pricePerKwh;
    public String currency;
    public double supplyKwh;
    public double demandKwh;
    public int activeMeters;
    public Instant computedAt;
}
