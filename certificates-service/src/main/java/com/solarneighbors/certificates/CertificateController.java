package com.solarneighbors.certificates;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

@RestController
@RequestMapping("/certificates")
@Tag(name = "Green certificates", description = "Issue and verify certificates of renewable origin")
public class CertificateController {

    public record IssueRequest(
            @NotBlank String exchangeReference,
            @NotNull Long producerId,
            String producerName,
            @NotBlank String producerGridConnectionId,
            @NotBlank String buyerName,
            @Positive double energyKwh,
            @NotBlank String gridDeclarationId) {
    }

    public record RevokeRequest(@NotBlank String reason) {
    }

    public record VerificationResult(String code, boolean valid, String reason, Certificate certificate) {
    }

    private final CertificateRepository repository;
    private final CertificateSigner signer;

    public CertificateController(CertificateRepository repository, CertificateSigner signer) {
        this.repository = repository;
        this.signer = signer;
    }

    @PostMapping
    @Operation(summary = "Issue a certificate for a declared exchange (idempotent per exchange)")
    public ResponseEntity<Certificate> issue(@Valid @RequestBody IssueRequest request) {
        // Idempotency: retrying the same exchange returns the existing certificate.
        var existing = repository.findByExchangeReference(request.exchangeReference());
        if (existing.isPresent()) {
            return ResponseEntity.ok(existing.get());
        }
        Certificate c = new Certificate();
        c.issuedAt = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        c.code = "GC-" + c.issuedAt.atZone(ZoneOffset.UTC).getYear() + "-"
                + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        c.exchangeReference = request.exchangeReference();
        c.producerId = request.producerId();
        c.producerName = request.producerName();
        c.producerGridConnectionId = request.producerGridConnectionId();
        c.buyerName = request.buyerName();
        c.energyKwh = request.energyKwh();
        c.energySource = "SOLAR";
        c.gridDeclarationId = request.gridDeclarationId();
        c.signature = signer.sign(c);
        return ResponseEntity.status(HttpStatus.CREATED).body(repository.save(c));
    }

    @GetMapping
    @Operation(summary = "List certificates (optionally for one producer)")
    public List<Certificate> list(@RequestParam(required = false) Long producerId) {
        return producerId == null ? repository.findAll() : repository.findByProducerId(producerId);
    }

    @GetMapping("/{code}")
    @Operation(summary = "Get a certificate by its public code")
    public Certificate get(@PathVariable String code) {
        return find(code);
    }

    @GetMapping("/{code}/verify")
    @Operation(summary = "Public verification link: is this certificate authentic and still valid?")
    public VerificationResult verify(@PathVariable String code) {
        Certificate c = repository.findByCode(code).orElse(null);
        if (c == null) {
            return new VerificationResult(code, false, "Unknown certificate", null);
        }
        if (c.revoked) {
            return new VerificationResult(code, false, "Revoked: " + c.revocationReason, c);
        }
        if (!signer.sign(c).equals(c.signature)) {
            return new VerificationResult(code, false, "Signature mismatch: data was altered", c);
        }
        return new VerificationResult(code, true, "Authentic certificate of solar origin", c);
    }

    @PostMapping("/{code}/revoke")
    @Operation(summary = "Revoke a certificate")
    public Certificate revoke(@PathVariable String code, @Valid @RequestBody RevokeRequest request) {
        Certificate c = find(code);
        c.revoked = true;
        c.revocationReason = request.reason();
        return repository.save(c);
    }

    private Certificate find(String code) {
        return repository.findByCode(code)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Certificate " + code + " not found"));
    }
}
