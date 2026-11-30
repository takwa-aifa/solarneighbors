package com.solarneighbors.exchanges.clients;

import java.time.Duration;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.ws.client.core.WebServiceTemplate;

import com.solarneighbors.grid.contract.DeclareInjectionRequest;
import com.solarneighbors.grid.contract.DeclareInjectionResponse;
import com.solarneighbors.grid.contract.GridSoapClientFactory;

import io.github.resilience4j.retry.annotation.Retry;

/** REST -> SOAP: declares the energy exchanged to the Grid Operator. */
@Component
public class GridOperatorClient {

    private static final Logger log = LoggerFactory.getLogger(GridOperatorClient.class);
    private final WebServiceTemplate template;

    public GridOperatorClient(@Value("${clients.grid-operator.url}") String url,
                              @Value("${clients.grid-operator.timeout-ms}") long timeoutMs) {
        this.template = GridSoapClientFactory.create(url, Duration.ofMillis(timeoutMs));
    }

    /**
     * Retry with exponential backoff on network errors only (see resilience4j.retry.instances.grid).
     * SOAP Faults (business errors) are not retried. The server is idempotent per exchangeReference.
     */
    @Retry(name = "grid")
    public DeclareInjectionResponse declareInjection(String gridConnectionId, double energyKwh, String exchangeReference) {
        log.info("SOAP DeclareInjection {} kWh for {} ({})", energyKwh, gridConnectionId, exchangeReference);
        DeclareInjectionRequest request = new DeclareInjectionRequest();
        request.setGridConnectionId(gridConnectionId);
        request.setEnergyKwh(energyKwh);
        request.setExchangeReference(exchangeReference);
        return (DeclareInjectionResponse) template.marshalSendAndReceive(request);
    }
}
