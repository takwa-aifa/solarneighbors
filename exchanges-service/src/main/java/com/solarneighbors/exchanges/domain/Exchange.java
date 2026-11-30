package com.solarneighbors.exchanges.domain;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

/** A purchase/contract between a buyer and a producer for a quantity of an offer. */
@Entity
public class Exchange {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    @Column(unique = true)
    public String reference;
    public Long offerId;
    public Long producerId;
    public String producerName;
    public String producerGridConnectionId;
    public String buyerName;
    public double quantityKwh;
    public double unitPrice;
    public String currency;
    /** LIVE (gRPC Price) or FALLBACK_LAST_KNOWN (circuit breaker). */
    public String priceSource;
    public double totalAmount;
    @Enumerated(EnumType.STRING)
    public ExchangeStatus status;
    public String gridDeclarationId;
    public String certificateCode;
    @Column(length = 1000)
    public String failureReason;
    public Instant createdAt;
    public Instant updatedAt;
}
