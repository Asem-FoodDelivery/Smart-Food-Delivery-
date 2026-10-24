package org.example.strategy;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class PromotionalPricingStrategy implements PricingStrategy {
    private final DiscountStrategy discountStrategy;

    public PromotionalPricingStrategy(DiscountStrategy discountStrategy) {
        if (discountStrategy == null) {
            throw new IllegalArgumentException("Discount strategy is required");
        }
        this.discountStrategy = discountStrategy;
    }

    public DiscountStrategy getDiscountStrategy() {
        return discountStrategy;
    }

    public BigDecimal calculateDiscountAmount(BigDecimal itemsSubtotal, BigDecimal deliveryFee) {
        NormalPricingStrategy.validateAmounts(itemsSubtotal, deliveryFee);
        BigDecimal grossTotal = itemsSubtotal.add(deliveryFee);
        return discountStrategy.calculateDiscount(grossTotal)
                .min(grossTotal)
                .setScale(2, RoundingMode.HALF_UP);
    }

    @Override
    public BigDecimal calculateFinalPrice(BigDecimal itemsSubtotal, BigDecimal deliveryFee) {
        BigDecimal grossTotal = itemsSubtotal.add(deliveryFee);
        BigDecimal discount = calculateDiscountAmount(itemsSubtotal, deliveryFee);
        return grossTotal.subtract(discount).setScale(2, RoundingMode.HALF_UP);
    }
}
