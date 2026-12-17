package org.example.strategy;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import org.example.service.SystemTimeService;
import org.example.service.TimeService;

public class PeakHourPricingStrategy implements PricingStrategy {
    private static final BigDecimal DEFAULT_SURGE_MULTIPLIER = new BigDecimal("1.20");

    private final TimeService timeService;
    private final BigDecimal surgeMultiplier;

    public PeakHourPricingStrategy() {
        this(new SystemTimeService(), DEFAULT_SURGE_MULTIPLIER);
    }

    public PeakHourPricingStrategy(BigDecimal surgeMultiplier) {
        this(new SystemTimeService(), surgeMultiplier);
    }

    public PeakHourPricingStrategy(TimeService timeService, BigDecimal surgeMultiplier) {
        if (timeService == null) {
            throw new IllegalArgumentException("Time service is required");
        }
        if (surgeMultiplier == null || surgeMultiplier.compareTo(BigDecimal.ONE) < 0) {
            throw new IllegalArgumentException("Surge multiplier must be at least 1.0");
        }
        this.timeService = timeService;
        this.surgeMultiplier = surgeMultiplier;
    }

    @Override
    public BigDecimal calculateFinalPrice(BigDecimal itemsSubtotal, BigDecimal deliveryFee) {
        NormalPricingStrategy.validateAmounts(itemsSubtotal, deliveryFee);
        BigDecimal baseAmount = itemsSubtotal.add(deliveryFee);
        if (isPeakHour()) {
            return baseAmount.multiply(surgeMultiplier).setScale(2, RoundingMode.HALF_UP);
        }
        return baseAmount.setScale(2, RoundingMode.HALF_UP);
    }

    private boolean isPeakHour() {
        LocalDateTime currentTime = timeService.now();
        int hour = currentTime.getHour();
        return (hour >= 12 && hour < 14) || (hour >= 18 && hour < 21);
    }
}
