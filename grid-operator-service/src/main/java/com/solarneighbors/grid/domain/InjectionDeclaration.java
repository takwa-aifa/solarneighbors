package com.solarneighbors.grid.domain;

import java.time.Instant;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

/** Energy fed into the grid by a producer for a given exchange. */
@Entity
public class InjectionDeclaration {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    public String declarationId;
    public String gridConnectionId;
    public double energyKwh;
    public String exchangeReference;
    public Instant declaredAt;
}
