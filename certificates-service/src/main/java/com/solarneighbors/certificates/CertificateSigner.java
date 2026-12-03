package com.solarneighbors.certificates;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class CertificateSigner {

    private final String secret;

    public CertificateSigner(@Value("${certificates.signing-secret}") String secret) {
        this.secret = secret;
    }

    public String sign(Certificate c) {
        String payload = String.join("|",
                c.code, c.exchangeReference, String.valueOf(c.producerId), c.producerGridConnectionId,
                String.format(Locale.ROOT, "%.4f", c.energyKwh), c.energySource,
                c.gridDeclarationId, c.issuedAt.toString(), secret);
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(payload.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
