package com.solarneighbors.price;

import com.solarneighbors.grpc.price.PriceQuote;
import com.solarneighbors.grpc.price.PriceRequest;
import com.solarneighbors.grpc.price.PriceServiceGrpc;

import io.grpc.stub.ServerCallStreamObserver;
import io.grpc.stub.StreamObserver;
import net.devh.boot.grpc.server.service.GrpcService;

@GrpcService
public class PriceGrpcService extends PriceServiceGrpc.PriceServiceImplBase {

    private final PriceCalculator calculator;
    private final PriceBroadcaster broadcaster;

    public PriceGrpcService(PriceCalculator calculator, PriceBroadcaster broadcaster) {
        this.calculator = calculator;
        this.broadcaster = broadcaster;
    }

    /** Unary RPC. */
    @Override
    public void getCurrentPrice(PriceRequest request, StreamObserver<PriceQuote> responseObserver) {
        responseObserver.onNext(calculator.current());
        responseObserver.onCompleted();
    }

    /** Server streaming RPC: the call stays open, every new price is pushed. */
    @Override
    public void streamPrices(PriceRequest request, StreamObserver<PriceQuote> responseObserver) {
        ServerCallStreamObserver<PriceQuote> observer = (ServerCallStreamObserver<PriceQuote>) responseObserver;
        broadcaster.subscribe(observer, calculator.current());
    }
}
