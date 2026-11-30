package com.solarneighbors.exchanges.web;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.solarneighbors.exchanges.domain.Exchange;
import com.solarneighbors.exchanges.domain.ExchangeRepository;
import com.solarneighbors.exchanges.domain.Invoice;
import com.solarneighbors.exchanges.domain.InvoiceRepository;
import com.solarneighbors.exchanges.service.ExchangeService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

@RestController
@Tag(name = "Exchanges & invoices", description = "Purchases, contracts and invoices")
public class ExchangeController {

    public record PurchaseRequest(@NotNull Long offerId, @NotBlank String buyerName, @Positive double quantityKwh) {
    }

    private final ExchangeService service;
    private final ExchangeRepository exchanges;
    private final InvoiceRepository invoices;

    public ExchangeController(ExchangeService service, ExchangeRepository exchanges, InvoiceRepository invoices) {
        this.service = service;
        this.exchanges = exchanges;
        this.invoices = invoices;
    }

    @PostMapping("/exchanges")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Buy kWh from an offer: price (gRPC) -> reservation -> grid declaration (SOAP) -> invoice -> certificate")
    public Exchange purchase(@Valid @RequestBody PurchaseRequest request) {
        return service.purchase(request.offerId(), request.buyerName(), request.quantityKwh());
    }

    @GetMapping("/exchanges")
    @Operation(summary = "List exchanges (most recent first)")
    public List<Exchange> list() {
        return exchanges.findAllByOrderByCreatedAtDesc();
    }

    @GetMapping("/exchanges/{id}")
    @Operation(summary = "Get an exchange")
    public Exchange get(@PathVariable Long id) {
        return find(id);
    }

    @PostMapping("/exchanges/{id}/certificate")
    @Operation(summary = "Retry certificate issuance for a DECLARED exchange")
    public Exchange retryCertificate(@PathVariable Long id) {
        return service.retryCertificate(find(id));
    }

    @GetMapping("/exchanges/{id}/invoice")
    @Operation(summary = "Get the invoice of an exchange")
    public Invoice invoiceOf(@PathVariable Long id) {
        return invoices.findByExchangeId(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No invoice for exchange " + id));
    }

    @GetMapping("/invoices")
    @Operation(summary = "List invoices")
    public List<Invoice> invoices() {
        return invoices.findAllByOrderByIssuedAtDesc();
    }

    private Exchange find(Long id) {
        return exchanges.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Exchange " + id + " not found"));
    }
}
