package org.example.domain;

import java.time.LocalDateTime;
import java.util.List;
import org.example.Service.TimeService;

public class ScheduledOrder extends Order {
    private final LocalDateTime scheduledDeliveryTime;

    public ScheduledOrder(
            User customer,
            Restaurant restaurant,
            DeliveryAddress deliveryAddress,
            List<OrderItem> items,
            LocalDateTime scheduledDeliveryTime
    ) {
        super(customer, restaurant, deliveryAddress, items);
        if (scheduledDeliveryTime == null) {
            throw new IllegalArgumentException("Scheduled delivery time is required");
        }
        this.scheduledDeliveryTime = scheduledDeliveryTime;
    }

    @Override
    public String getOrderType() {
        return TYPE_SCHEDULED;
    }

    public LocalDateTime getScheduledDeliveryTime() {
        return scheduledDeliveryTime;
    }

    @Override
    public void validateOrderRules(TimeService timeService) {
        if (timeService == null) {
            throw new IllegalArgumentException("Time service is required to validate scheduled orders");
        }
        if (!scheduledDeliveryTime.isAfter(timeService.now())) {
            throw new IllegalArgumentException("Scheduled orders require a future delivery time");
        }
    }
}
