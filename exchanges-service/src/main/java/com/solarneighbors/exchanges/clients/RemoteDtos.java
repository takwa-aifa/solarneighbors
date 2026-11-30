package com.solarneighbors.exchanges.clients;

import java.time.Instant;

/** Views of the other services' resources (only the fields we need). */
public final class RemoteDtos {

    private RemoteDtos() {
    }

    public record OfferView(Long id, Long producerId, String producerName, String producerGridConnectionId,
                            double quantityKwh, double remainingKwh, Instant slotStart, Instant slotEnd,
                            String status) {
    }

    public record QuantityRequest(double quantityKwh) {
    }

    public record IssueCertificateRequest(String exchangeReference, Long producerId, String producerName,
                                          String producerGridConnectionId, String buyerName, double energyKwh,
                                          String gridDeclarationId) {
    }

    public record CertificateView(String code, String exchangeReference, double energyKwh, String energySource,
                                  Instant issuedAt) {
    }

    public record PriceView(double pricePerKwh, String currency, double supplyKwh, double demandKwh,
                            Instant computedAt, String source) {
    }
}
