package com.solarneighbors.exchanges.service;

import java.time.Instant;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.ws.soap.client.SoapFaultClientException;

import com.solarneighbors.exchanges.clients.CertificatesClient;
import com.solarneighbors.exchanges.clients.GridOperatorClient;
import com.solarneighbors.exchanges.clients.PriceClient;
import com.solarneighbors.exchanges.clients.ProducersClient;
import com.solarneighbors.exchanges.clients.RemoteDtos.CertificateView;
import com.solarneighbors.exchanges.clients.RemoteDtos.IssueCertificateRequest;
import com.solarneighbors.exchanges.clients.RemoteDtos.OfferView;
import com.solarneighbors.exchanges.clients.RemoteDtos.PriceView;
import com.solarneighbors.exchanges.domain.Exchange;
import com.solarneighbors.exchanges.domain.ExchangeRepository;
import com.solarneighbors.exchanges.domain.ExchangeStatus;
import com.solarneighbors.exchanges.domain.Invoice;
import com.solarneighbors.exchanges.domain.InvoiceRepository;
import com.solarneighbors.grid.contract.DeclareInjectionResponse;

/**
 * Orchestration of a purchase (simple saga):
 * 1. GET offer (REST Producers)       2. current price (gRPC Price, circuit breaker)
 * 3. reserve kWh (REST Producers)     4. declare injection (SOAP Grid, retry + backoff)
 * 5. invoice                          6. green certificate (REST Certificates)
 * If step 4 fails, the reservation is released (compensation) and the exchange is FAILED.
 */
@Service
public class ExchangeService {

    private static final Logger log = LoggerFactory.getLogger(ExchangeService.class);

    private final ProducersClient producers;
    private final PriceClient price;
    private final GridOperatorClient grid;
    private final CertificatesClient certificates;
    private final ExchangeRepository exchanges;
    private final InvoiceRepository invoices;
    private final double vatRate;

    public ExchangeService(ProducersClient producers, PriceClient price, GridOperatorClient grid,
                           CertificatesClient certificates, ExchangeRepository exchanges, InvoiceRepository invoices,
                           @Value("${invoices.vat-rate}") double vatRate) {
        this.producers = producers;
        this.price = price;
        this.grid = grid;
        this.certificates = certificates;
        this.exchanges = exchanges;
        this.invoices = invoices;
        this.vatRate = vatRate;
    }

    public Exchange purchase(Long offerId, String buyerName, double quantityKwh) {
        // 1. Offer
        OfferView offer = producers.getOffer(offerId);
        if (!"AVAILABLE".equals(offer.status()) && !"PARTIALLY_SOLD".equals(offer.status())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Offer " + offerId + " is " + offer.status());
        }
        if (quantityKwh > offer.remainingKwh() + 1e-9) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Only " + offer.remainingKwh() + " kWh remaining on offer " + offerId);
        }

        // 2. Price (gRPC + circuit breaker / fallback)
        PriceView quote = price.currentPrice();

        // 3. Reservation
        producers.reserve(offerId, quantityKwh);

        Exchange ex = new Exchange();
        ex.reference = "EX-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        ex.offerId = offerId;
        ex.producerId = offer.producerId();
        ex.producerName = offer.producerName();
        ex.producerGridConnectionId = offer.producerGridConnectionId();
        ex.buyerName = buyerName;
        ex.quantityKwh = quantityKwh;
        ex.unitPrice = quote.pricePerKwh();
        ex.currency = quote.currency();
        ex.priceSource = quote.source();
        ex.totalAmount = round(quantityKwh * quote.pricePerKwh());
        ex.status = ExchangeStatus.PENDING;
        ex.createdAt = Instant.now();
        ex.updatedAt = ex.createdAt;
        ex = exchanges.save(ex);

        // 4. Declaration to the grid operator (SOAP, retry with backoff)
        try {
            DeclareInjectionResponse declaration =
                    grid.declareInjection(ex.producerGridConnectionId, quantityKwh, ex.reference);
            ex.gridDeclarationId = declaration.getDeclarationId();
            ex.status = ExchangeStatus.DECLARED;
        } catch (Exception e) {
            String reason = e instanceof SoapFaultClientException fault
                    ? "Grid operator refused: " + fault.getFaultStringOrReason()
                    : "Grid operator unreachable: " + e.getMessage();
            log.warn("Exchange {} failed at grid declaration: {}", ex.reference, reason);
            compensate(ex);
            ex.status = ExchangeStatus.FAILED;
            ex.failureReason = reason;
            ex.updatedAt = Instant.now();
            return exchanges.save(ex);
        }

        // 5. Invoice
        createInvoice(ex);

        // 6. Green certificate
        issueCertificate(ex);
        ex.updatedAt = Instant.now();
        return exchanges.save(ex);
    }

    /** Retries the certificate issuance for a DECLARED exchange (e.g. Certificates service was down). */
    public Exchange retryCertificate(Exchange ex) {
        if (ex.status != ExchangeStatus.DECLARED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Exchange is " + ex.status + ", expected DECLARED");
        }
        issueCertificate(ex);
        ex.updatedAt = Instant.now();
        return exchanges.save(ex);
    }

    private void issueCertificate(Exchange ex) {
        try {
            CertificateView certificate = certificates.issue(new IssueCertificateRequest(
                    ex.reference, ex.producerId, ex.producerName, ex.producerGridConnectionId,
                    ex.buyerName, ex.quantityKwh, ex.gridDeclarationId));
            ex.certificateCode = certificate.code();
            ex.status = ExchangeStatus.CERTIFIED;
            ex.failureReason = null;
        } catch (Exception e) {
            // The exchange stays DECLARED; the certificate can be re-issued later.
            log.warn("Certificate not issued for {}: {}", ex.reference, e.getMessage());
            ex.failureReason = "Certificate pending: " + e.getMessage();
        }
    }

    private void compensate(Exchange ex) {
        try {
            producers.release(ex.offerId, ex.quantityKwh);
        } catch (Exception e) {
            log.error("Compensation failed for {}: {}", ex.reference, e.getMessage());
        }
    }

    private void createInvoice(Exchange ex) {
        Invoice inv = new Invoice();
        inv.invoiceNumber = "INV-" + ex.reference.substring(3);
        inv.exchangeId = ex.id;
        inv.exchangeReference = ex.reference;
        inv.buyerName = ex.buyerName;
        inv.producerId = ex.producerId;
        inv.producerName = ex.producerName;
        inv.quantityKwh = ex.quantityKwh;
        inv.unitPrice = ex.unitPrice;
        inv.amountExclTax = ex.totalAmount;
        inv.vatRate = vatRate;
        inv.vatAmount = round(ex.totalAmount * vatRate);
        inv.amountInclTax = round(inv.amountExclTax + inv.vatAmount);
        inv.currency = ex.currency;
        inv.issuedAt = Instant.now();
        invoices.save(inv);
    }

    private static double round(double v) {
        return Math.round(v * 1000.0) / 1000.0;
    }
}
