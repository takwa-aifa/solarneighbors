package com.solarneighbors.certificates;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface CertificateRepository extends JpaRepository<Certificate, Long> {
    Optional<Certificate> findByCode(String code);

    Optional<Certificate> findByExchangeReference(String exchangeReference);

    List<Certificate> findByProducerId(Long producerId);
}
