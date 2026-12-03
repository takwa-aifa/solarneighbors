package com.solarneighbors.certificates;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

/** Certificate of renewable (solar) origin for one energy exchange. */
@Entity
public class Certificate {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    @Column(unique = true)
    public String code;
    @Column(unique = true)
    public String exchangeReference;
    public Long producerId;
    public String producerName;
    public String producerGridConnectionId;
    public String buyerName;
    public double energyKwh;
    public String energySource;
    public String gridDeclarationId;
    public Instant issuedAt;
    /** SHA-256 over the certified fields + server secret: detects any tampering. */
    public String signature;
    public boolean revoked;
    public String revocationReason;
}
