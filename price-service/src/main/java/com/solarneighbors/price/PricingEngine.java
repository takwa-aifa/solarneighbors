package com.solarneighbors.price;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Supply/demand pricing:
 *   price = basePrice * (demand + 1) / (supply + 1), clamped to [minPrice, maxPrice].
 * More solar production than consumption => cheaper energy; the opposite => more expensive.
 */
@Component
public class PricingEngine {

    private final double basePrice;
    private final double minPrice;
    private final double maxPrice;

    public PricingEngine(@Value("${pricing.base-price}") double basePrice,
                         @Value("${pricing.min-price}") double minPrice,
                         @Value("${pricing.max-price}") double maxPrice) {
        this.basePrice = basePrice;
        this.minPrice = minPrice;
        this.maxPrice = maxPrice;
    }

    public double compute(double supplyKwh, double demandKwh) {
        double raw = basePrice * (demandKwh + 1.0) / (supplyKwh + 1.0);
        double clamped = Math.max(minPrice, Math.min(maxPrice, raw));
        return Math.round(clamped * 10_000.0) / 10_000.0;
    }

    public double basePrice() {
        return basePrice;
    }
}
