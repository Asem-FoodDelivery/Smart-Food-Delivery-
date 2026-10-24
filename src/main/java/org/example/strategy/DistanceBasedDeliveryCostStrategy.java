package org.example.strategy;

import java.math.BigDecimal;
import java.math.RoundingMode;
import org.example.domain.Order;

public class DistanceBasedDeliveryCostStrategy implements DeliveryCostStrategy {
    private static final BigDecimal DEFAULT_BASE_FEE = new BigDecimal("2.00");
    private static final BigDecimal DEFAULT_PER_KM_RATE = new BigDecimal("0.50");

    private final BigDecimal baseFee;
    private final BigDecimal perKmRate;

    public DistanceBasedDeliveryCostStrategy() {
        this(DEFAULT_BASE_FEE, DEFAULT_PER_KM_RATE);
    }

    public DistanceBasedDeliveryCostStrategy(BigDecimal baseFee, BigDecimal perKmRate) {
        if (baseFee == null || baseFee.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Base delivery fee cannot be negative");
        }
        if (perKmRate == null || perKmRate.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Per-kilometer rate cannot be negative");
        }
        this.baseFee = baseFee;
        this.perKmRate = perKmRate;
    }

    @Override
    public BigDecimal calculateDeliveryCost(Order order) {
        if (order == null) {
            throw new IllegalArgumentException("Order is required");
        }
        double distanceKm = order.getDeliveryDistanceKm();
        if (distanceKm < 0) {
            throw new IllegalArgumentException("Delivery distance cannot be negative");
        }
        BigDecimal distanceComponent = perKmRate.multiply(BigDecimal.valueOf(distanceKm));
        return baseFee
                .add(distanceComponent)
                .add(order.getAdditionalDeliveryFee())
                .setScale(2, RoundingMode.HALF_UP);
    }
}
