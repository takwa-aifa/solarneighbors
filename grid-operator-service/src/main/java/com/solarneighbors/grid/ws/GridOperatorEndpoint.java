package com.solarneighbors.grid.ws;

import java.time.Instant;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ws.server.endpoint.annotation.Endpoint;
import org.springframework.ws.server.endpoint.annotation.PayloadRoot;
import org.springframework.ws.server.endpoint.annotation.RequestPayload;
import org.springframework.ws.server.endpoint.annotation.ResponsePayload;

import com.solarneighbors.grid.contract.CheckConnectionRequest;
import com.solarneighbors.grid.contract.CheckConnectionResponse;
import com.solarneighbors.grid.contract.DeclareInjectionRequest;
import com.solarneighbors.grid.contract.DeclareInjectionResponse;
import com.solarneighbors.grid.contract.GridNamespace;
import com.solarneighbors.grid.domain.ConnectionPoint;
import com.solarneighbors.grid.domain.ConnectionPointRepository;
import com.solarneighbors.grid.domain.InjectionDeclaration;
import com.solarneighbors.grid.domain.InjectionDeclarationRepository;

@Endpoint
public class GridOperatorEndpoint {

    private static final Logger log = LoggerFactory.getLogger(GridOperatorEndpoint.class);

    private final ConnectionPointRepository connectionPoints;
    private final InjectionDeclarationRepository declarations;

    public GridOperatorEndpoint(ConnectionPointRepository connectionPoints,
                                InjectionDeclarationRepository declarations) {
        this.connectionPoints = connectionPoints;
        this.declarations = declarations;
    }

    @PayloadRoot(namespace = GridNamespace.NS, localPart = "CheckConnectionRequest")
    @ResponsePayload
    public CheckConnectionResponse checkConnection(@RequestPayload CheckConnectionRequest request) {
        log.info("SOAP CheckConnection {}", request.getGridConnectionId());
        ConnectionPoint point = find(request.getGridConnectionId());

        CheckConnectionResponse response = new CheckConnectionResponse();
        response.setGridConnectionId(point.gridConnectionId);
        response.setConnected(point.isActive());
        response.setStatus(point.status);
        response.setZone(point.zone);
        response.setMaxInjectionKw(point.maxInjectionKw);
        return response;
    }

    @PayloadRoot(namespace = GridNamespace.NS, localPart = "DeclareInjectionRequest")
    @ResponsePayload
    public DeclareInjectionResponse declareInjection(@RequestPayload DeclareInjectionRequest request) {
        log.info("SOAP DeclareInjection {} kWh from {} (exchange {})",
                request.getEnergyKwh(), request.getGridConnectionId(), request.getExchangeReference());

        if (request.getEnergyKwh() <= 0) {
            throw new GridFaultException("energyKwh must be strictly positive");
        }
        if (request.getExchangeReference() == null || request.getExchangeReference().isBlank()) {
            throw new GridFaultException("exchangeReference is required");
        }
        ConnectionPoint point = find(request.getGridConnectionId());
        if (!point.isActive()) {
            throw new GridFaultException("Connection point " + point.gridConnectionId + " is " + point.status);
        }

        // Idempotency: a retried call for the same exchange returns the same declaration.
        InjectionDeclaration declaration = declarations.findByExchangeReference(request.getExchangeReference())
                .orElseGet(() -> {
                    InjectionDeclaration d = new InjectionDeclaration();
                    d.declarationId = "DECL-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
                    d.gridConnectionId = point.gridConnectionId;
                    d.energyKwh = request.getEnergyKwh();
                    d.exchangeReference = request.getExchangeReference();
                    d.declaredAt = Instant.now();
                    return declarations.save(d);
                });

        DeclareInjectionResponse response = new DeclareInjectionResponse();
        response.setDeclarationId(declaration.declarationId);
        response.setAccepted(true);
        response.setGridConnectionId(declaration.gridConnectionId);
        response.setEnergyKwh(declaration.energyKwh);
        response.setDeclaredAt(declaration.declaredAt.toString());
        return response;
    }

    private ConnectionPoint find(String gridConnectionId) {
        if (gridConnectionId == null || gridConnectionId.isBlank()) {
            throw new GridFaultException("gridConnectionId is required");
        }
        return connectionPoints.findById(gridConnectionId)
                .orElseThrow(() -> new GridFaultException("Unknown grid connection point: " + gridConnectionId));
    }
}
