package org.example.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import org.example.service.TimeService;

public class ExpressOrder extends Order {
    public static final BigDecimal DEFAULT_EXPRESS_FEE = new BigDecimal("5.00");

    private final BigDecimal expressFee;

    public ExpressOrder(
            User customer,
            Restaurant restaurant,
            DeliveryAddress deliveryAddress,
            List<OrderItem> items
    ) {
        this(customer, restaurant, deliveryAddress, items, DEFAULT_EXPRESS_FEE);
    }

    public ExpressOrder(
            User customer,
            Restaurant restaurant,
            DeliveryAddress deliveryAddress,
            List<OrderItem> items,
            BigDecimal expressFee
    ) {
        super(customer, restaurant, deliveryAddress, items);
        if (expressFee == null || expressFee.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Express orders require an additional delivery fee");
        }
        this.expressFee = expressFee.setScale(2, RoundingMode.HALF_UP);
    }

    @Override
    public String getOrderType() {
        return TYPE_EXPRESS;
    }

    @Override
    public BigDecimal getAdditionalDeliveryFee() {
        return expressFee;
    }

    @Override
    public void validateOrderRules(TimeService timeService) {
        if (expressFee.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Express orders require an additional delivery fee");
        }
    }
}
