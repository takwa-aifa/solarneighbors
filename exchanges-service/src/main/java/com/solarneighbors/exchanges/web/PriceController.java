package com.solarneighbors.exchanges.web;

import java.io.IOException;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import com.solarneighbors.exchanges.clients.PriceClient;
import com.solarneighbors.exchanges.clients.RemoteDtos.PriceView;

import io.grpc.stub.StreamObserver;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

/** Exposes the Price gRPC service to web clients (REST + Server-Sent Events). */
@RestController
@Tag(name = "Price", description = "Dynamic price (bridged from the gRPC Price service)")
public class PriceController {

    private final PriceClient priceClient;

    public PriceController(PriceClient priceClient) {
        this.priceClient = priceClient;
    }

    @GetMapping("/prices/current")
    @Operation(summary = "Current price (gRPC unary GetCurrentPrice, circuit breaker with last-known fallback)")
    public PriceView current() {
        return priceClient.currentPrice();
    }

    @GetMapping(value = "/prices/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @Operation(summary = "Live price as Server-Sent Events (bridged from gRPC server streaming StreamPrices)")
    public SseEmitter stream() {
        SseEmitter emitter = new SseEmitter(0L); // no timeout
        Runnable[] cancel = new Runnable[1];
        cancel[0] = priceClient.streamPrices(new StreamObserver<>() {
            @Override
            public void onNext(PriceView value) {
                try {
                    emitter.send(SseEmitter.event().name("price").data(value, MediaType.APPLICATION_JSON));
                } catch (IOException | IllegalStateException e) {
                    if (cancel[0] != null) {
                        cancel[0].run();
                    }
                }
            }

            @Override
            public void onError(Throwable t) {
                emitter.completeWithError(t);
            }

            @Override
            public void onCompleted() {
                emitter.complete();
            }
        });
        emitter.onCompletion(cancel[0]);
        emitter.onTimeout(cancel[0]);
        emitter.onError(e -> cancel[0].run());
        return emitter;
    }
}
