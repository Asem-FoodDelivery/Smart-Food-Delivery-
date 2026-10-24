package org.example.strategy;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class ExpressDeliveryPricingStrategy implements PricingStrategy {
    private static final BigDecimal DEFAULT_EXPRESS_SURCHARGE = new BigDecimal("4.00");

    private final BigDecimal expressSurcharge;

    public ExpressDeliveryPricingStrategy() {
        this(DEFAULT_EXPRESS_SURCHARGE);
    }

    public ExpressDeliveryPricingStrategy(BigDecimal expressSurcharge) {
        if (expressSurcharge == null || expressSurcharge.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Express surcharge must be greater than zero");
        }
        this.expressSurcharge = expressSurcharge;
    }

    @Override
    public BigDecimal calculateFinalPrice(BigDecimal itemsSubtotal, BigDecimal deliveryFee) {
        NormalPricingStrategy.validateAmounts(itemsSubtotal, deliveryFee);
        return itemsSubtotal.add(deliveryFee).add(expressSurcharge).setScale(2, RoundingMode.HALF_UP);
    }
}
