package com.solarneighbors.grid.contract;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlRootElement;
import jakarta.xml.bind.annotation.XmlType;

@XmlRootElement(name = "CheckConnectionResponse")
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "", propOrder = {"gridConnectionId", "connected", "status", "zone", "maxInjectionKw"})
public class CheckConnectionResponse {

    @XmlElement(required = true)
    private String gridConnectionId;
    @XmlElement(required = true)
    private boolean connected;
    @XmlElement(required = true)
    private String status;
    @XmlElement(required = true)
    private String zone;
    @XmlElement(required = true)
    private double maxInjectionKw;

    public String getGridConnectionId() {
        return gridConnectionId;
    }

    public void setGridConnectionId(String gridConnectionId) {
        this.gridConnectionId = gridConnectionId;
    }

    public boolean isConnected() {
        return connected;
    }

    public void setConnected(boolean connected) {
        this.connected = connected;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getZone() {
        return zone;
    }

    public void setZone(String zone) {
        this.zone = zone;
    }

    public double getMaxInjectionKw() {
        return maxInjectionKw;
    }

    public void setMaxInjectionKw(double maxInjectionKw) {
        this.maxInjectionKw = maxInjectionKw;
    }
}
