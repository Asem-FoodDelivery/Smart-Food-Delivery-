package org.example.strategy;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class NoDiscountStrategy implements DiscountStrategy {

    @Override
    public BigDecimal calculateDiscount(BigDecimal amount) {
        return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    }
}
