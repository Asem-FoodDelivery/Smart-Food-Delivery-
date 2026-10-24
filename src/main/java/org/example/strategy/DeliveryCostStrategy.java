package org.example.strategy;

import java.math.BigDecimal;
import org.example.domain.Order;

public interface DeliveryCostStrategy {
    BigDecimal calculateDeliveryCost(Order order);
}
