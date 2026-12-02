package com.solarneighbors.grid.ws;

import org.springframework.ws.soap.server.endpoint.annotation.FaultCode;
import org.springframework.ws.soap.server.endpoint.annotation.SoapFault;

/** Business error returned to the caller as a standardized SOAP Fault (soap:Client). */
@SoapFault(faultCode = FaultCode.CLIENT)
public class GridFaultException extends RuntimeException {
    public GridFaultException(String message) {
        super(message);
    }
}
