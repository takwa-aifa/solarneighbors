package com.solarneighbors.grid.contract;

import java.time.Duration;

import org.springframework.oxm.jaxb.Jaxb2Marshaller;
import org.springframework.ws.client.core.WebServiceTemplate;
import org.springframework.ws.transport.http.HttpUrlConnectionMessageSender;

/**
 * Builds a WebServiceTemplate able to call the Grid Operator SOAP service,
 * with explicit connection/read timeouts.
 */
public final class GridSoapClientFactory {

    private GridSoapClientFactory() {
    }

    public static WebServiceTemplate create(String uri, Duration timeout) {
        Jaxb2Marshaller marshaller = new Jaxb2Marshaller();
        marshaller.setClassesToBeBound(
                CheckConnectionRequest.class, CheckConnectionResponse.class,
                DeclareInjectionRequest.class, DeclareInjectionResponse.class);
        try {
            marshaller.afterPropertiesSet();
        } catch (Exception e) {
            throw new IllegalStateException("Cannot initialise JAXB marshaller", e);
        }

        HttpUrlConnectionMessageSender sender = new HttpUrlConnectionMessageSender();
        sender.setConnectionTimeout(timeout);
        sender.setReadTimeout(timeout);

        WebServiceTemplate template = new WebServiceTemplate(marshaller);
        template.setDefaultUri(uri);
        template.setMessageSender(sender);
        return template;
    }
}
