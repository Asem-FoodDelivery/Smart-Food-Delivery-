package org.example.repository;

import java.util.ArrayList;
import java.util.List;
import org.example.domain.Order;
import org.example.domain.User;

public class InMemoryOrderRepository implements OrderRepository {
    private final List<Order> orders = new ArrayList<>();

    @Override
    public void save(Order order) {
        if (order == null) {
            throw new IllegalArgumentException("Order is required");
        }
        if (!orders.contains(order)) {
            orders.add(order);
        }
    }

    @Override
    public List<Order> findAll() {
        return List.copyOf(orders);
    }

    @Override
    public List<Order> findByCustomer(User customer) {
        List<Order> result = new ArrayList<>();
        if (customer == null) {
            return result;
        }

        for (Order order : orders) {
            if (customer.equals(order.getCustomer())) {
                result.add(order);
            }
        }

        return result;
    }
}
