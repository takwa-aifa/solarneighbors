package com.solarneighbors.meters;

import java.time.Instant;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;

import com.solarneighbors.grpc.meters.AggregatedProduction;
import com.solarneighbors.grpc.meters.AggregationRequest;
import com.solarneighbors.grpc.meters.MeterReading;
import com.solarneighbors.grpc.meters.MeterServiceGrpc;
import com.solarneighbors.grpc.meters.ReadingSummary;

import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import net.devh.boot.grpc.server.service.GrpcService;

@GrpcService
public class MeterGrpcService extends MeterServiceGrpc.MeterServiceImplBase {

    private static final Logger log = LoggerFactory.getLogger(MeterGrpcService.class);

    private final MeterReadingRepository repository;
    private final int defaultWindowSeconds;

    public MeterGrpcService(MeterReadingRepository repository,
                            @Value("${meters.default-window-seconds:60}") int defaultWindowSeconds) {
        this.repository = repository;
        this.defaultWindowSeconds = defaultWindowSeconds;
    }

    /** Client streaming: one StreamObserver per open stream, answers once on completion. */
    @Override
    public StreamObserver<MeterReading> sendReadings(StreamObserver<ReadingSummary> responseObserver) {
        return new StreamObserver<>() {
            private int count;
            private double production;
            private double consumption;

            @Override
            public void onNext(MeterReading reading) {
                if (reading.getMeterId().isBlank() || reading.getProductionKwh() < 0 || reading.getConsumptionKwh() < 0) {
                    log.warn("Ignoring invalid reading: {}", reading);
                    return;
                }
                MeterReadingEntity entity = new MeterReadingEntity();
                entity.meterId = reading.getMeterId();
                entity.productionKwh = reading.getProductionKwh();
                entity.consumptionKwh = reading.getConsumptionKwh();
                entity.readingTime = reading.getTimestampEpochMs() > 0
                        ? Instant.ofEpochMilli(reading.getTimestampEpochMs())
                        : Instant.now();
                entity.receivedAt = Instant.now();
                repository.save(entity);
                count++;
                production += reading.getProductionKwh();
                consumption += reading.getConsumptionKwh();
            }

            @Override
            public void onError(Throwable t) {
                log.warn("Reading stream aborted by client after {} readings: {}", count, t.getMessage());
            }

            @Override
            public void onCompleted() {
                log.info("Reading stream completed: {} readings, {} kWh produced", count, round(production));
                responseObserver.onNext(ReadingSummary.newBuilder()
                        .setReceivedCount(count)
                        .setTotalProductionKwh(round(production))
                        .setTotalConsumptionKwh(round(consumption))
                        .setMessage("Readings stored")
                        .build());
                responseObserver.onCompleted();
            }
        };
    }

    /** Unary: aggregated production over a sliding window. */
    @Override
    public void getAggregatedProduction(AggregationRequest request,
                                        StreamObserver<AggregatedProduction> responseObserver) {
        int window = request.getWindowSeconds() > 0 ? request.getWindowSeconds() : defaultWindowSeconds;
        if (window > 86_400) {
            responseObserver.onError(Status.INVALID_ARGUMENT
                    .withDescription("window_seconds must be <= 86400").asRuntimeException());
            return;
        }
        Instant since = Instant.now().minusSeconds(window);
        responseObserver.onNext(AggregatedProduction.newBuilder()
                .setTotalProductionKwh(round(repository.sumProductionSince(since)))
                .setTotalConsumptionKwh(round(repository.sumConsumptionSince(since)))
                .setActiveMeters((int) repository.countActiveMetersSince(since))
                .setWindowSeconds(window)
                .build());
        responseObserver.onCompleted();
    }

    private static double round(double v) {
        return Math.round(v * 1000.0) / 1000.0;
    }
}
