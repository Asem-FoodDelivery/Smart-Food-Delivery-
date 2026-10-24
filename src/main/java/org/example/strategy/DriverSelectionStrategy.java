package org.example.strategy;

import java.util.List;
import java.util.Optional;
import org.example.domain.DeliveryDriver;
import org.example.domain.Order;

public interface DriverSelectionStrategy {
    Optional<DeliveryDriver> selectDriver(List<DeliveryDriver> drivers, Order order);
}
