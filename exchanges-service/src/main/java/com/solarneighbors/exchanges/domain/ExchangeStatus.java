package com.solarneighbors.exchanges.domain;

public enum ExchangeStatus {
    /** Offer reserved, price fixed. */
    PENDING,
    /** Energy declared to the grid operator, invoice issued. */
    DECLARED,
    /** Green certificate issued: exchange complete. */
    CERTIFIED,
    /** Grid declaration failed: reservation released (compensation). */
    FAILED
}
