package com.solarneighbors.meters;

import java.time.Instant;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MeterReadingRepository extends JpaRepository<MeterReadingEntity, Long> {

    @Query("select coalesce(sum(r.productionKwh), 0.0) from MeterReadingEntity r where r.readingTime >= :since")
    double sumProductionSince(@Param("since") Instant since);

    @Query("select coalesce(sum(r.consumptionKwh), 0.0) from MeterReadingEntity r where r.readingTime >= :since")
    double sumConsumptionSince(@Param("since") Instant since);

    @Query("select count(distinct r.meterId) from MeterReadingEntity r where r.readingTime >= :since")
    long countActiveMetersSince(@Param("since") Instant since);

    List<MeterReadingEntity> findTop50ByMeterIdOrderByReadingTimeDesc(String meterId);
}
