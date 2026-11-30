package com.solarneighbors.exchanges.clients;

import org.springframework.http.HttpStatusCode;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

/** Translates a failed REST call into an HTTP error for our own client. */
public final class RemoteCallException {

    private RemoteCallException() {
    }

    public static ResponseStatusException translate(String service, Exception e) {
        if (e instanceof RestClientResponseException r) {
            HttpStatusCode status = r.getStatusCode();
            String body = r.getResponseBodyAsString();
            return new ResponseStatusException(status, service + " answered " + status.value()
                    + (body.isBlank() ? "" : ": " + body));
        }
        if (e instanceof ResourceAccessException) {
            return new ResponseStatusException(HttpStatusCode.valueOf(503), service + " unreachable");
        }
        return new ResponseStatusException(HttpStatusCode.valueOf(502), service + " error: " + e.getMessage());
    }
}
