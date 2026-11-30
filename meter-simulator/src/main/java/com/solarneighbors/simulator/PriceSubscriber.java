package com.solarneighbors.simulator;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import com.solarneighbors.grpc.price.PriceQuote;
import com.solarneighbors.grpc.price.PriceRequest;
import com.solarneighbors.grpc.price.PriceServiceGrpc;

import io.grpc.stub.StreamObserver;
import net.devh.boot.grpc.client.inject.GrpcClient;

/** A "smart home display" subscribed to the live price (gRPC server streaming). Reconnects on error. */
@Component
public class PriceSubscriber {

    private static final Logger log = LoggerFactory.getLogger(PriceSubscriber.class);
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();

    @GrpcClient("price")
    private PriceServiceGrpc.PriceServiceStub priceStub;

    @EventListener(ApplicationReadyEvent.class)
    public void start() {
        scheduler.schedule(this::subscribe, 5, TimeUnit.SECONDS);
    }

    private void subscribe() {
        priceStub.streamPrices(PriceRequest.newBuilder().setClientId("meter-simulator").build(), new StreamObserver<>() {
            @Override
            public void onNext(PriceQuote q) {
                log.info("[live price] {} {}/kWh (supply {} kWh, demand {} kWh)",
                        q.getPricePerKwh(), q.getCurrency(), q.getSupplyKwh(), q.getDemandKwh());
            }

            @Override
            public void onError(Throwable t) {
                log.warn("Price stream lost ({}), reconnecting in 5s", t.getMessage());
                scheduler.schedule(PriceSubscriber.this::subscribe, 5, TimeUnit.SECONDS);
            }

            @Override
            public void onCompleted() {
                scheduler.schedule(PriceSubscriber.this::subscribe, 5, TimeUnit.SECONDS);
            }
        });
    }
}
