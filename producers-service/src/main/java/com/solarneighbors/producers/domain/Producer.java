package com.solarneighbors.producers.domain;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

/** A household equipped with solar panels. */
@Entity
public class Producer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    public String name;
    public String address;
    @Column(unique = true)
    public String gridConnectionId;
    public String meterId;
    public double panelCapacityKw;
    public boolean gridVerified;
    public String gridZone;
    public Instant createdAt;
}
