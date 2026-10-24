package org.example.strategy;

import java.math.BigDecimal;

public interface PricingStrategy {
    BigDecimal calculateFinalPrice(BigDecimal itemsSubtotal, BigDecimal deliveryFee);
}
