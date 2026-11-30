package com.solarneighbors.exchanges.domain;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ExchangeRepository extends JpaRepository<Exchange, Long> {
    List<Exchange> findAllByOrderByCreatedAtDesc();
}
