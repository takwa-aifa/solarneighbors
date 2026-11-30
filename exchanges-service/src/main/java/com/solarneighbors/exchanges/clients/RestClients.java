package com.solarneighbors.exchanges.clients;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/** REST clients with explicit timeouts (builder provided by Spring Boot, with its Jackson config). */
@Configuration
public class RestClients {

    @Bean
    RestClient producersRestClient(RestClient.Builder builder,
                                   @Value("${clients.producers.url}") String url,
                                   @Value("${clients.http-timeout-ms}") int timeoutMs) {
        return build(builder, url, timeoutMs);
    }

    @Bean
    RestClient certificatesRestClient(RestClient.Builder builder,
                                      @Value("${clients.certificates.url}") String url,
                                      @Value("${clients.http-timeout-ms}") int timeoutMs) {
        return build(builder, url, timeoutMs);
    }

    private static RestClient build(RestClient.Builder builder, String baseUrl, int timeoutMs) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(timeoutMs);
        factory.setReadTimeout(timeoutMs);
        return builder.clone().baseUrl(baseUrl).requestFactory(factory).build();
    }
}
