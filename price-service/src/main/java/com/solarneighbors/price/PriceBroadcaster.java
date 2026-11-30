package com.solarneighbors.price;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.solarneighbors.grpc.price.PriceQuote;

import io.grpc.stub.ServerCallStreamObserver;

/** Keeps the open server-streaming calls and pushes every new price to them. */
@Component
public class PriceBroadcaster {

    private static final Logger log = LoggerFactory.getLogger(PriceBroadcaster.class);
    private final Set<ServerCallStreamObserver<PriceQuote>> subscribers = ConcurrentHashMap.newKeySet();

    public void subscribe(ServerCallStreamObserver<PriceQuote> observer, PriceQuote initial) {
        observer.setOnCancelHandler(() -> {
            subscribers.remove(observer);
            log.info("Price subscriber left ({} remaining)", subscribers.size());
        });
        subscribers.add(observer);
        log.info("New price subscriber ({} total)", subscribers.size());
        send(observer, initial);
    }

    public void broadcast(PriceQuote quote) {
        for (ServerCallStreamObserver<PriceQuote> observer : subscribers) {
            send(observer, quote);
        }
    }

    private void send(ServerCallStreamObserver<PriceQuote> observer, PriceQuote quote) {
        // StreamObserver is not thread-safe: serialize writes per subscriber.
        synchronized (observer) {
            try {
                if (!observer.isCancelled()) {
                    observer.onNext(quote);
                }
            } catch (Exception e) {
                subscribers.remove(observer);
            }
        }
    }
}
