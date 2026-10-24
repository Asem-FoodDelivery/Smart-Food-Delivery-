package org.example.strategy;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class NormalPricingStrategy implements PricingStrategy {

    @Override
    public BigDecimal calculateFinalPrice(BigDecimal itemsSubtotal, BigDecimal deliveryFee) {
        validateAmounts(itemsSubtotal, deliveryFee);
        return itemsSubtotal.add(deliveryFee).setScale(2, RoundingMode.HALF_UP);
    }

    static void validateAmounts(BigDecimal itemsSubtotal, BigDecimal deliveryFee) {
        if (itemsSubtotal == null || itemsSubtotal.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Items subtotal cannot be negative");
        }
        if (deliveryFee == null || deliveryFee.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Delivery fee cannot be negative");
        }
    }
}
