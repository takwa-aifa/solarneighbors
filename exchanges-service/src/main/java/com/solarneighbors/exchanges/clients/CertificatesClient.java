package com.solarneighbors.exchanges.clients;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.solarneighbors.exchanges.clients.RemoteDtos.CertificateView;
import com.solarneighbors.exchanges.clients.RemoteDtos.IssueCertificateRequest;

/** REST -> REST: Green Certificates service. */
@Component
public class CertificatesClient {

    private final RestClient rest;

    public CertificatesClient(@Qualifier("certificatesRestClient") RestClient rest) {
        this.rest = rest;
    }

    public CertificateView issue(IssueCertificateRequest request) {
        try {
            return rest.post().uri("/certificates").body(request).retrieve().body(CertificateView.class);
        } catch (RestClientException e) {
            throw RemoteCallException.translate("Certificates service", e);
        }
    }
}
