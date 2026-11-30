package com.solarneighbors.simulator;

import java.util.List;
import java.util.Random;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.solarneighbors.grpc.meters.MeterReading;
import com.solarneighbors.grpc.meters.MeterServiceGrpc;
import com.solarneighbors.grpc.meters.ReadingSummary;

import io.grpc.stub.StreamObserver;
import net.devh.boot.grpc.client.inject.GrpcClient;

/**
 * Simulates smart meters: every tick, one reading per meter is pushed on an open
 * client-streaming call (SendReadings). After batch-size ticks the stream is closed
 * and the server answers with a ReadingSummary, then a new stream is opened.
 *
 * Production follows a "sun" sine wave (accelerated day) so the price visibly moves.
 */
@Component
public class MeterSimulator {

    private static final Logger log = LoggerFactory.getLogger(MeterSimulator.class);

    @GrpcClient("meters")
    private MeterServiceGrpc.MeterServiceStub asyncStub;

    private final List<String> meterIds;
    private final int batchSize;
    private final long dayPeriodMs;
    private final Random random = new Random();

    private StreamObserver<MeterReading> requestStream;
    private int ticksInStream;

    public MeterSimulator(@Value("${simulator.meter-ids}") List<String> meterIds,
                          @Value("${simulator.batch-size}") int batchSize,
                          @Value("${simulator.day-period-ms}") long dayPeriodMs) {
        this.meterIds = meterIds;
        this.batchSize = batchSize;
        this.dayPeriodMs = dayPeriodMs;
    }

    @Scheduled(fixedRateString = "${simulator.interval-ms}", initialDelay = 5000)
    public synchronized void tick() {
        try {
            if (requestStream == null) {
                openStream();
            }
            long now = System.currentTimeMillis();
            double sun = Math.max(0, Math.sin(2 * Math.PI * (now % dayPeriodMs) / dayPeriodMs)); // 0..1
            for (int i = 0; i < meterIds.size(); i++) {
                double capacity = 0.6 + 0.15 * i;
                double production = round(capacity * sun * (0.85 + 0.3 * random.nextDouble()));
                double consumption = round(0.35 + 0.4 * random.nextDouble());
                requestStream.onNext(MeterReading.newBuilder()
                        .setMeterId(meterIds.get(i))
                        .setProductionKwh(production)
                        .setConsumptionKwh(consumption)
                        .setTimestampEpochMs(now)
                        .build());
            }
            if (++ticksInStream >= batchSize) {
                requestStream.onCompleted(); // server sends the ReadingSummary
                requestStream = null;
            }
        } catch (Exception e) {
            log.warn("Could not send readings: {}", e.getMessage());
            resetStream();
        }
    }

    private void openStream() {
        ticksInStream = 0;
        requestStream = asyncStub.sendReadings(new StreamObserver<>() {
            @Override
            public void onNext(ReadingSummary summary) {
                log.info("Meters acknowledged {} readings ({} kWh produced, {} kWh consumed)",
                        summary.getReceivedCount(), summary.getTotalProductionKwh(), summary.getTotalConsumptionKwh());
            }

            @Override
            public void onError(Throwable t) {
                log.warn("Reading stream error: {}", t.getMessage());
                resetStream();
            }

            @Override
            public void onCompleted() {
                // nothing: summary already logged
            }
        });
        log.info("Opened a new client stream for {} meters", meterIds.size());
    }

    private synchronized void resetStream() {
        requestStream = null;
    }

    private static double round(double v) {
        return Math.round(v * 1000.0) / 1000.0;
    }
}
