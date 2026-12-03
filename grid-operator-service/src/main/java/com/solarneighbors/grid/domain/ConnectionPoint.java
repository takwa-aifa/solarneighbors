package com.solarneighbors.grid.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

/** A household's physical connection to the electrical grid (like a PRM / delivery point). */
@Entity
public class ConnectionPoint {

    @Id
    public String gridConnectionId;
    public String ownerName;
    /** ACTIVE or SUSPENDED */
    public String status;
    public String zone;
    public double maxInjectionKw;

    public ConnectionPoint() {
    }

    public ConnectionPoint(String id, String ownerName, String status, String zone, double maxInjectionKw) {
        this.gridConnectionId = id;
        this.ownerName = ownerName;
        this.status = status;
        this.zone = zone;
        this.maxInjectionKw = maxInjectionKw;
    }

    public boolean isActive() {
        return "ACTIVE".equals(status);
    }
}
