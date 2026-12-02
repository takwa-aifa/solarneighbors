package com.solarneighbors.grid.contract;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlRootElement;
import jakarta.xml.bind.annotation.XmlType;

@XmlRootElement(name = "CheckConnectionRequest")
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "", propOrder = {"gridConnectionId"})
public class CheckConnectionRequest {

    @XmlElement(required = true)
    private String gridConnectionId;

    public String getGridConnectionId() {
        return gridConnectionId;
    }

    public void setGridConnectionId(String gridConnectionId) {
        this.gridConnectionId = gridConnectionId;
    }
}
