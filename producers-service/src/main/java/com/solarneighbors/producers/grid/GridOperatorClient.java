package com.solarneighbors.producers.grid;

import java.time.Duration;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.ws.client.WebServiceIOException;
import org.springframework.ws.client.core.WebServiceTemplate;
import org.springframework.ws.soap.client.SoapFaultClientException;

import com.solarneighbors.grid.contract.CheckConnectionRequest;
import com.solarneighbors.grid.contract.CheckConnectionResponse;
import com.solarneighbors.grid.contract.GridSoapClientFactory;

/** REST -> SOAP: asks the Grid Operator whether a household is connected. */
@Component
public class GridOperatorClient {

    private static final Logger log = LoggerFactory.getLogger(GridOperatorClient.class);
    private final WebServiceTemplate template;

    public GridOperatorClient(@Value("${clients.grid-operator.url}") String url,
                              @Value("${clients.grid-operator.timeout-ms}") long timeoutMs) {
        this.template = GridSoapClientFactory.create(url, Duration.ofMillis(timeoutMs));
    }

    public CheckConnectionResponse checkConnection(String gridConnectionId) {
        CheckConnectionRequest request = new CheckConnectionRequest();
        request.setGridConnectionId(gridConnectionId);
        try {
            return (CheckConnectionResponse) template.marshalSendAndReceive(request);
        } catch (SoapFaultClientException fault) {
            // Business error from the grid operator (unknown connection point...)
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,
                    "Grid operator refused: " + fault.getFaultStringOrReason());
        } catch (WebServiceIOException io) {
            log.error("Grid operator unreachable: {}", io.getMessage());
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Grid operator unreachable");
        }
    }
}
