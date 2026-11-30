package com.solarneighbors.price;

import java.time.Instant;
import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import com.solarneighbors.grpc.meters.AggregatedProduction;
import com.solarneighbors.grpc.meters.AggregationRequest;
import com.solarneighbors.grpc.meters.MeterServiceGrpc;
import com.solarneighbors.grpc.price.PriceQuote;

import net.devh.boot.grpc.client.inject.GrpcClient;

/**
 * Periodically asks Meters (gRPC unary) for the aggregated production,
 * recomputes the price, stores it and broadcasts it to streaming subscribers.
 */
@Service
public class PriceCalculator {

    private static final Logger log = LoggerFactory.getLogger(PriceCalculator.class);

    @GrpcClient("meters")
    private MeterServiceGrpc.MeterServiceBlockingStub metersStub;

    private final PricingEngine engine;
    private final PriceRecordRepository repository;
    private final PriceBroadcaster broadcaster;
    private final String currency;
    private final int windowSeconds;
    private final long timeoutMs;

    private volatile PriceQuote current;

    public PriceCalculator(PricingEngine engine, PriceRecordRepository repository, PriceBroadcaster broadcaster,
                           @Value("${pricing.currency}") String currency,
                           @Value("${pricing.window-seconds}") int windowSeconds,
                           @Value("${pricing.meters-timeout-ms}") long timeoutMs) {
        this.engine = engine;
        this.repository = repository;
        this.broadcaster = broadcaster;
        this.currency = currency;
        this.windowSeconds = windowSeconds;
        this.timeoutMs = timeoutMs;
        // Until the first computation: last stored price, otherwise base price.
        this.current = repository.findTopByOrderByComputedAtDesc()
                .map(this::toQuote)
                .orElseGet(() -> PriceQuote.newBuilder()
                        .setPricePerKwh(engine.basePrice())
                        .setCurrency(currency)
                        .setComputedAtEpochMs(System.currentTimeMillis())
                        .build());
    }

    @Scheduled(fixedRateString = "${pricing.refresh-ms}", initialDelay = 3000)
    public void recompute() {
        AggregatedProduction aggregate;
        try {
            aggregate = metersStub
                    .withDeadlineAfter(timeoutMs, TimeUnit.MILLISECONDS) // explicit timeout
                    .getAggregatedProduction(AggregationRequest.newBuilder().setWindowSeconds(windowSeconds).build());
        } catch (Exception e) {
            log.warn("Meters unavailable, keeping last price {} ({})", current.getPricePerKwh(), e.getMessage());
            return;
        }

        double supply = aggregate.getTotalProductionKwh();
        double demand = aggregate.getTotalConsumptionKwh();
        double price = engine.compute(supply, demand);

        PriceRecord record = new PriceRecord();
        record.pricePerKwh = price;
        record.currency = currency;
        record.supplyKwh = supply;
        record.demandKwh = demand;
        record.activeMeters = aggregate.getActiveMeters();
        record.computedAt = Instant.now();
        repository.save(record);

        current = toQuote(record);
        log.info("New price {} {}/kWh (supply={} kWh, demand={} kWh, meters={})",
                price, currency, supply, demand, aggregate.getActiveMeters());
        broadcaster.broadcast(current);
    }

    public PriceQuote current() {
        return current;
    }

    private PriceQuote toQuote(PriceRecord r) {
        return PriceQuote.newBuilder()
                .setPricePerKwh(r.pricePerKwh)
                .setCurrency(r.currency)
                .setSupplyKwh(r.supplyKwh)
                .setDemandKwh(r.demandKwh)
                .setComputedAtEpochMs(r.computedAt.toEpochMilli())
                .build();
    }
}
