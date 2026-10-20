package org.example.Service;

import java.util.List;
import org.example.domain.DeliveryAddress;
import org.example.domain.MenuItem;
import org.example.domain.Order;
import org.example.domain.OrderItem;
import org.example.domain.Restaurant;
import org.example.domain.User;

public class OrderService {

    public void cancelOrder(Order order) {
        if (order == null) {
            throw new IllegalArgumentException("Order is required");
        }
        order.markCancelled();
    }

    public void startPreparing(Order order) {
        if (order == null) {
            throw new IllegalArgumentException("Order is required");
        }
        order.markPreparing();
    }

    public Order placeOrder(
            User customer,
            Restaurant restaurant,
            DeliveryAddress deliveryAddress,
            List<OrderItem> items
    ) {
        if (customer == null) {
            throw new IllegalArgumentException("Customer is required");
        }
        if (restaurant == null) {
            throw new IllegalArgumentException("Restaurant is required");
        }
        if (!restaurant.isOpen()) {
            throw new IllegalArgumentException("Orders cannot be placed with a closed restaurant");
        }
        if (deliveryAddress == null
                || deliveryAddress.getStreet() == null
                || deliveryAddress.getStreet().isBlank()
                || deliveryAddress.getZone() == null
                || deliveryAddress.getZone().isBlank()) {
            throw new IllegalArgumentException("A valid delivery address is required");
        }
        if (!restaurant.getDeliveryZone().equalsIgnoreCase(deliveryAddress.getZone().trim())) {
            throw new IllegalArgumentException("Restaurant is outside the delivery zone");
        }
        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException("Order must contain at least one item");
        }

        for (OrderItem orderItem : items) {
            if (orderItem == null) {
                throw new IllegalArgumentException("Order item is required");
            }
            if (orderItem.getQuantity() <= 0) {
                throw new IllegalArgumentException("Quantity must be greater than zero");
            }

            MenuItem menuItem = orderItem.getMenuItem();
            if (menuItem == null || !restaurant.getMenuItems().contains(menuItem)) {
                throw new IllegalArgumentException("Item does not belong to this restaurant");
            }
            if (!menuItem.isAvailable()) {
                throw new IllegalArgumentException("Unavailable items cannot be ordered");
            }
        }

        Order order = new Order(customer, restaurant, deliveryAddress, items);
        if (order.getTotal().compareTo(restaurant.getMinimumOrderValue()) < 0) {
            throw new IllegalArgumentException("Order total is below the minimum order value");
        }

        return order;
    }
}
