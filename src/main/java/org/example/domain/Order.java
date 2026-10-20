package org.example.domain;

import java.math.BigDecimal;
import java.util.List;

public class Order {
    public static final String PENDING = "PENDING";
    public static final String CANCELLED = "CANCELLED";
    public static final String PREPARING = "PREPARING";

    private final User customer;
    private final Restaurant restaurant;
    private final DeliveryAddress deliveryAddress;
    private final List<OrderItem> items;
    private String status;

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

    public BigDecimal getTotal() {
        BigDecimal total = BigDecimal.ZERO;

        for (OrderItem item : items) {
            total = total.add(item.getSubtotal());
        }

        return total;
    }
}
