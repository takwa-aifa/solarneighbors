package com.solarneighbors.producers.domain;

import java.time.Instant;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Version;

/** A surplus offer: quantity of kWh available during a time slot. */
@Entity
public class Offer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    public Long producerId;
    public double quantityKwh;
    public double remainingKwh;
    public Instant slotStart;
    public Instant slotEnd;
    @Enumerated(EnumType.STRING)
    public OfferStatus status;
    public Instant createdAt;
    /** Optimistic locking: two concurrent reservations cannot oversell an offer. */
    @Version
    public Long version;

    public void refreshStatus() {
        if (status == OfferStatus.CANCELLED) {
            return;
        }
        if (remainingKwh <= 0.0001) {
            remainingKwh = 0;
            status = OfferStatus.SOLD_OUT;
        } else if (remainingKwh < quantityKwh) {
            status = OfferStatus.PARTIALLY_SOLD;
        } else {
            status = OfferStatus.AVAILABLE;
        }
    }
}
