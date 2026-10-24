package org.example.Service;

import java.math.BigDecimal;
import org.example.domain.Order;
import org.example.domain.Payment;

public interface PaymentService {
    Payment processPayment(Order order, String method, BigDecimal amountTendered);
}
