package com.solarneighbors.gateway;

import java.nio.charset.StandardCharsets;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;

import reactor.core.publisher.Mono;

/**
 * Authentication at the single entry point:
 * - public (no key): GET on offers, prices and certificates (marketplace browsing + public verification link)
 * - everything else under /api/v1 requires the header X-API-KEY (or ?apiKey=...).
 */
@Component
public class ApiKeyAuthenticationFilter implements GlobalFilter, Ordered {

    private final String apiKey;

    public ApiKeyAuthenticationFilter(@Value("${gateway.api-key}") String apiKey) {
        this.apiKey = apiKey;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getPath().value();

        if (!path.startsWith("/api/v1/") || isPublic(request.getMethod(), path)
                || HttpMethod.OPTIONS.equals(request.getMethod())) {
            return chain.filter(exchange);
        }

        String provided = request.getHeaders().getFirst("X-API-KEY");
        if (provided == null) {
            provided = request.getQueryParams().getFirst("apiKey");
        }
        if (apiKey.equals(provided)) {
            return chain.filter(exchange);
        }

        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(HttpStatus.UNAUTHORIZED);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        byte[] body = "{\"status\":401,\"error\":\"Unauthorized\",\"message\":\"Missing or invalid X-API-KEY\"}"
                .getBytes(StandardCharsets.UTF_8);
        DataBuffer buffer = response.bufferFactory().wrap(body);
        return response.writeWith(Mono.just(buffer));
    }

    private boolean isPublic(HttpMethod method, String path) {
        return HttpMethod.GET.equals(method)
                && (path.startsWith("/api/v1/offers")
                || path.startsWith("/api/v1/prices")
                || path.startsWith("/api/v1/certificates"));
    }

    @Override
    public int getOrder() {
        return -100; // before routing
    }
}
