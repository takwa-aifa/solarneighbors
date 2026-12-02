package com.solarneighbors.grid.ws;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.ws.wsdl.wsdl11.DefaultWsdl11Definition;
import org.springframework.xml.xsd.SimpleXsdSchema;
import org.springframework.xml.xsd.XsdSchema;

import com.solarneighbors.grid.contract.GridNamespace;

/**
 * The MessageDispatcherServlet is auto-configured by Spring Boot on /ws (spring.webservices.path).
 * WSDL published at: http://localhost:8086/ws/grid.wsdl
 */
@Configuration
public class WebServiceConfig {

    @Bean(name = "grid")
    public DefaultWsdl11Definition gridWsdl(XsdSchema gridSchema) {
        DefaultWsdl11Definition definition = new DefaultWsdl11Definition();
        definition.setPortTypeName("GridOperatorPort");
        definition.setServiceName("GridOperatorService");
        definition.setLocationUri("/ws");
        definition.setTargetNamespace(GridNamespace.NS);
        definition.setSchema(gridSchema);
        return definition;
    }

    @Bean
    public XsdSchema gridSchema() {
        return new SimpleXsdSchema(new ClassPathResource("grid.xsd"));
    }
}
