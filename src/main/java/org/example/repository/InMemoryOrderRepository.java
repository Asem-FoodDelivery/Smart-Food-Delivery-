package org.example.repository;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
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
        if (customer == null) {
            return List.of();
        }
        return orders.stream()
                .filter(order -> customer.equals(order.getCustomer()))
                .collect(Collectors.toList());
    }
}
