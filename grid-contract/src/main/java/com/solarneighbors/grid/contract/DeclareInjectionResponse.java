package com.solarneighbors.grid.contract;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlRootElement;
import jakarta.xml.bind.annotation.XmlType;

@XmlRootElement(name = "DeclareInjectionResponse")
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "", propOrder = {"declarationId", "accepted", "gridConnectionId", "energyKwh", "declaredAt"})
public class DeclareInjectionResponse {

    @XmlElement(required = true)
    private String declarationId;
    @XmlElement(required = true)
    private boolean accepted;
    @XmlElement(required = true)
    private String gridConnectionId;
    @XmlElement(required = true)
    private double energyKwh;
    @XmlElement(required = true)
    private String declaredAt;

    public String getDeclarationId() {
        return declarationId;
    }

    public void setDeclarationId(String declarationId) {
        this.declarationId = declarationId;
    }

    public boolean isAccepted() {
        return accepted;
    }

    public void setAccepted(boolean accepted) {
        this.accepted = accepted;
    }

    public String getGridConnectionId() {
        return gridConnectionId;
    }

    public void setGridConnectionId(String gridConnectionId) {
        this.gridConnectionId = gridConnectionId;
    }

    public double getEnergyKwh() {
        return energyKwh;
    }

    public void setEnergyKwh(double energyKwh) {
        this.energyKwh = energyKwh;
    }

    public String getDeclaredAt() {
        return declaredAt;
    }

    public void setDeclaredAt(String declaredAt) {
        this.declaredAt = declaredAt;
    }
}
