package org.example.repository;

import java.util.List;
import org.example.domain.Order;
import org.example.domain.User;

public interface OrderRepository {
    void save(Order order);

    List<Order> findAll();

    List<Order> findByCustomer(User customer);
}
