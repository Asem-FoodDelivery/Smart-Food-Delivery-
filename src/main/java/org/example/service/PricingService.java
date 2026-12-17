package org.example.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import org.example.domain.Order;
import org.example.strategy.DeliveryCostStrategy;
import org.example.strategy.DistanceBasedDeliveryCostStrategy;
import org.example.strategy.NormalPricingStrategy;
import org.example.strategy.PricingStrategy;
import org.example.strategy.PromotionalPricingStrategy;

public class PricingService {
    private DeliveryCostStrategy deliveryCostStrategy;
    private PricingStrategy pricingStrategy;

    public PricingService() {
        this(new DistanceBasedDeliveryCostStrategy(), new NormalPricingStrategy());
    }

    public PricingService(PricingStrategy pricingStrategy) {
        this(new DistanceBasedDeliveryCostStrategy(), pricingStrategy);
    }

    public PricingService(DeliveryCostStrategy deliveryCostStrategy, PricingStrategy pricingStrategy) {
        setDeliveryCostStrategy(deliveryCostStrategy);
        setPricingStrategy(pricingStrategy);
    }

    public void setDeliveryCostStrategy(DeliveryCostStrategy deliveryCostStrategy) {
        if (deliveryCostStrategy == null) {
            throw new IllegalArgumentException("Delivery cost strategy is required");
        }
        this.deliveryCostStrategy = deliveryCostStrategy;
    }

    public void setPricingStrategy(PricingStrategy pricingStrategy) {
        if (pricingStrategy == null) {
            throw new IllegalArgumentException("Pricing strategy is required");
        }
        this.pricingStrategy = pricingStrategy;
    }

    public DeliveryCostStrategy getDeliveryCostStrategy() {
        return deliveryCostStrategy;
    }

    public PricingStrategy getPricingStrategy() {
        return pricingStrategy;
    }

    public BigDecimal calculateDeliveryFee(Order order) {
        if (order == null) {
            throw new IllegalArgumentException("Order is required");
        }
        BigDecimal deliveryFee = deliveryCostStrategy.calculateDeliveryCost(order);
        order.setDeliveryFee(deliveryFee);
        return deliveryFee;
    }

    public BigDecimal calculateFinalBill(Order order) {
        BigDecimal deliveryFee = calculateDeliveryFee(order);
        BigDecimal itemsSubtotal = order.getTotal();

        if (pricingStrategy instanceof PromotionalPricingStrategy) {
            PromotionalPricingStrategy promotionalStrategy = (PromotionalPricingStrategy) pricingStrategy;
            order.setDiscountAmount(
                    promotionalStrategy.calculateDiscountAmount(itemsSubtotal, deliveryFee)
            );
        } else {
            order.setDiscountAmount(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
        }

        BigDecimal finalPrice = pricingStrategy.calculateFinalPrice(itemsSubtotal, deliveryFee);
        order.setFinalBill(finalPrice);
        return finalPrice;
    }

    public String formatDeliveryFee(Order order) {
        if (order == null) {
            throw new IllegalArgumentException("Order is required");
        }
        return "Delivery Fee: $" + order.getDeliveryFee().setScale(2, RoundingMode.HALF_UP);
    }

    public String formatBillSummary(Order order) {
        if (order == null) {
            throw new IllegalArgumentException("Order is required");
        }
        return "Subtotal: $" + order.getTotal().setScale(2, RoundingMode.HALF_UP)
                + " | " + formatDeliveryFee(order)
                + " | Discount: $" + order.getDiscountAmount().setScale(2, RoundingMode.HALF_UP)
                + " | Final Bill: $" + order.getFinalBill().setScale(2, RoundingMode.HALF_UP);
    }
}
