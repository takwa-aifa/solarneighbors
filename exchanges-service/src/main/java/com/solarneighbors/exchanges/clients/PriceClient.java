package com.solarneighbors.exchanges.clients;

import java.time.Instant;
import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.solarneighbors.exchanges.clients.RemoteDtos.PriceView;
import com.solarneighbors.grpc.price.PriceQuote;
import com.solarneighbors.grpc.price.PriceRequest;
import com.solarneighbors.grpc.price.PriceServiceGrpc;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.grpc.Context;
import io.grpc.stub.StreamObserver;
import net.devh.boot.grpc.client.inject.GrpcClient;

/** REST -> gRPC: Price service (unary with circuit breaker + server streaming). */
@Component
public class PriceClient {

    private static final Logger log = LoggerFactory.getLogger(PriceClient.class);

    @GrpcClient("price")
    private PriceServiceGrpc.PriceServiceBlockingStub blockingStub;

    @GrpcClient("price")
    private PriceServiceGrpc.PriceServiceStub asyncStub;

    private final long timeoutMs;
    private volatile PriceView lastKnown;

    public PriceClient(@Value("${clients.price.timeout-ms}") long timeoutMs,
                       @Value("${clients.price.default-price}") double defaultPrice) {
        this.timeoutMs = timeoutMs;
        this.lastKnown = new PriceView(defaultPrice, "TND", 0, 0, Instant.now(), "DEFAULT");
    }

    @CircuitBreaker(name = "price", fallbackMethod = "lastKnownPrice")
    public PriceView currentPrice() {
        PriceQuote quote = blockingStub
                .withDeadlineAfter(timeoutMs, TimeUnit.MILLISECONDS) // explicit timeout
                .getCurrentPrice(PriceRequest.newBuilder().setClientId("exchanges-service").build());
        PriceView view = toView(quote, "LIVE");
        lastKnown = view;
        return view;
    }

    /** Fallback of the circuit breaker: last price successfully obtained. */
    public PriceView lastKnownPrice(Throwable t) {
        log.warn("Price service unavailable ({}), using last known price {}", t.toString(), lastKnown.pricePerKwh());
        return new PriceView(lastKnown.pricePerKwh(), lastKnown.currency(), lastKnown.supplyKwh(),
                lastKnown.demandKwh(), lastKnown.computedAt(), "FALLBACK_LAST_KNOWN");
    }

    /**
     * Subscribes to the gRPC server stream. Returns a handle to cancel the subscription.
     */
    public Runnable streamPrices(StreamObserver<PriceView> listener) {
        Context.CancellableContext context = Context.current().withCancellation();
        context.run(() -> asyncStub.streamPrices(
                PriceRequest.newBuilder().setClientId("exchanges-sse").build(),
                new StreamObserver<>() {
                    @Override
                    public void onNext(PriceQuote quote) {
                        PriceView view = toView(quote, "LIVE");
                        lastKnown = view;
                        listener.onNext(view);
                    }

                    @Override
                    public void onError(Throwable t) {
                        listener.onError(t);
                    }

                    @Override
                    public void onCompleted() {
                        listener.onCompleted();
                    }
                }));
        return () -> context.cancel(null);
    }

    private static PriceView toView(PriceQuote q, String source) {
        return new PriceView(q.getPricePerKwh(), q.getCurrency(), q.getSupplyKwh(), q.getDemandKwh(),
                Instant.ofEpochMilli(q.getComputedAtEpochMs()), source);
    }
}
