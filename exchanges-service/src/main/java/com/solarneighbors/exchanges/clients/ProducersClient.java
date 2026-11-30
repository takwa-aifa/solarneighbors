package com.solarneighbors.exchanges.clients;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.solarneighbors.exchanges.clients.RemoteDtos.OfferView;
import com.solarneighbors.exchanges.clients.RemoteDtos.QuantityRequest;

/** REST -> REST: Producers & Offers service. */
@Component
public class ProducersClient {

    private final RestClient rest;

    public ProducersClient(@Qualifier("producersRestClient") RestClient rest) {
        this.rest = rest;
    }

    public OfferView getOffer(Long offerId) {
        try {
            return rest.get().uri("/offers/{id}", offerId).retrieve().body(OfferView.class);
        } catch (RestClientException e) {
            throw RemoteCallException.translate("Producers service", e);
        }
    }

    public OfferView reserve(Long offerId, double quantityKwh) {
        try {
            return rest.post().uri("/offers/{id}/reservations", offerId)
                    .body(new QuantityRequest(quantityKwh)).retrieve().body(OfferView.class);
        } catch (RestClientException e) {
            throw RemoteCallException.translate("Producers service", e);
        }
    }

    public void release(Long offerId, double quantityKwh) {
        try {
            rest.post().uri("/offers/{id}/releases", offerId)
                    .body(new QuantityRequest(quantityKwh)).retrieve().toBodilessEntity();
        } catch (RestClientException e) {
            throw RemoteCallException.translate("Producers service", e);
        }
    }
}
