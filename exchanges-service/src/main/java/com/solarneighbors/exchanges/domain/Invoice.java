package com.solarneighbors.exchanges.domain;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

@Entity
public class Invoice {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    @Column(unique = true)
    public String invoiceNumber;
    public Long exchangeId;
    public String exchangeReference;
    public String buyerName;
    public Long producerId;
    public String producerName;
    public double quantityKwh;
    public double unitPrice;
    public double amountExclTax;
    public double vatRate;
    public double vatAmount;
    public double amountInclTax;
    public String currency;
    public Instant issuedAt;
}
