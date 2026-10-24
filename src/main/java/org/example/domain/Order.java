package org.example.domain;

import java.math.BigDecimal;
import java.util.List;

public class Order {
    public static final String PENDING = "PENDING";
    public static final String CANCELLED = "CANCELLED";
    public static final String PREPARING = "PREPARING";
    public static final String OUT_FOR_DELIVERY = "OUT_FOR_DELIVERY";
    public static final String DELIVERED = "DELIVERED";

    private final User customer;
    private final Restaurant restaurant;
    private final DeliveryAddress deliveryAddress;
    private final List<OrderItem> items;
    private String status;
    private DeliveryDriver assignedDriver;

    public Order(
            User customer,
            Restaurant restaurant,
            DeliveryAddress deliveryAddress,
            List<OrderItem> items
    ) {
        this.customer = customer;
        this.restaurant = restaurant;
        this.deliveryAddress = deliveryAddress;
        this.items = List.copyOf(items);
        this.status = PENDING;
    }

    public User getCustomer() {
        return customer;
    }

    public Restaurant getRestaurant() {
        return restaurant;
    }

    public DeliveryAddress getDeliveryAddress() {
        return deliveryAddress;
    }

    public List<OrderItem> getItems() {
        return items;
    }

    public String getStatus() {
        return status;
    }

    public DeliveryDriver getAssignedDriver() {
        return assignedDriver;
    }

    public void assignDriver(DeliveryDriver driver) {
        if (driver == null) {
            throw new IllegalArgumentException("Driver is required");
        }
        if (CANCELLED.equals(status) || DELIVERED.equals(status)) {
            throw new IllegalStateException("Cannot assign driver to a " + status.toLowerCase() + " order");
        }
        this.assignedDriver = driver;
    }

    public void markPreparing() {
        if (!PENDING.equals(status)) {
            throw new IllegalStateException("Only pending orders can be prepared");
        }
        status = PREPARING;
    }

    public void markCancelled() {
        if (!PENDING.equals(status)) {
            throw new IllegalStateException("Only pending orders can be cancelled");
        }
        status = CANCELLED;
    }

    public void markOutForDelivery() {
        if (CANCELLED.equals(status) || DELIVERED.equals(status)) {
            throw new IllegalStateException("Order cannot be dispatched in current state: " + status);
        }
        if (assignedDriver == null) {
            throw new IllegalStateException("Cannot mark order out for delivery without an assigned driver");
        }
        status = OUT_FOR_DELIVERY;
    }

    public void markDelivered() {
        if (!OUT_FOR_DELIVERY.equals(status)) {
            throw new IllegalStateException("Only orders out for delivery can be marked as delivered");
        }
        status = DELIVERED;
    }

    public BigDecimal getTotal() {
        BigDecimal total = BigDecimal.ZERO;

        for (OrderItem item : items) {
            total = total.add(item.getSubtotal());
        }

        return total;
    }
}
