package com.solarneighbors.exchanges.domain;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface InvoiceRepository extends JpaRepository<Invoice, Long> {
    Optional<Invoice> findByExchangeId(Long exchangeId);

    List<Invoice> findAllByOrderByIssuedAtDesc();
}
