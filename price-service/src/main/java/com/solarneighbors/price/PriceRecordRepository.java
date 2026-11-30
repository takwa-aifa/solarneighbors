package com.solarneighbors.price;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface PriceRecordRepository extends JpaRepository<PriceRecord, Long> {
    Optional<PriceRecord> findTopByOrderByComputedAtDesc();

    List<PriceRecord> findTop30ByOrderByComputedAtDesc();
}
