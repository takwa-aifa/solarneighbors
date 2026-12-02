package com.solarneighbors.producers.web;

import java.time.Instant;

import com.solarneighbors.producers.domain.Offer;
import com.solarneighbors.producers.domain.OfferStatus;
import com.solarneighbors.producers.domain.Producer;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public final class Dtos {

    private Dtos() {
    }

    public record CreateProducerRequest(
            @NotBlank String name,
            @NotBlank String address,
            @NotBlank String gridConnectionId,
            @NotBlank String meterId,
            @Positive double panelCapacityKw) {
    }

    public record UpdateProducerRequest(
            @NotBlank String name,
            @NotBlank String address,
            @Positive double panelCapacityKw) {
    }

    public record CreateOfferRequest(
            @Positive double quantityKwh,
            @NotNull Instant slotStart,
            @NotNull Instant slotEnd) {
    }

    public record QuantityRequest(@Positive double quantityKwh) {
    }

    /** Offer enriched with producer info (used by the Exchanges service). */
    public record OfferView(
            Long id,
            Long producerId,
            String producerName,
            String producerGridConnectionId,
            String producerMeterId,
            double quantityKwh,
            double remainingKwh,
            Instant slotStart,
            Instant slotEnd,
            OfferStatus status,
            Instant createdAt) {

        public static OfferView of(Offer o, Producer p) {
            return new OfferView(o.id, o.producerId,
                    p != null ? p.name : null,
                    p != null ? p.gridConnectionId : null,
                    p != null ? p.meterId : null,
                    o.quantityKwh, o.remainingKwh, o.slotStart, o.slotEnd, o.status, o.createdAt);
        }
    }
}
