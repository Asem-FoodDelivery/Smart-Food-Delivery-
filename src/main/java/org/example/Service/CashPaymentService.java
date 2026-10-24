package org.example.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import org.example.domain.Order;
import org.example.domain.Payment;

public class CashPaymentService implements PaymentService {

    @Override
    public Payment processPayment(Order order, String method, BigDecimal amountTendered) {
        if (order == null) {
            throw new IllegalArgumentException("Order is required");
        }
        if (Order.CANCELLED.equals(order.getStatus())) {
            order.markPaymentFailed();
            throw new IllegalStateException("Cannot process payment for a cancelled order");
        }
        if (Order.DELIVERED.equals(order.getStatus())) {
            throw new IllegalStateException("Delivered orders cannot be modified");
        }
        if (method == null || !Payment.CASH.equalsIgnoreCase(method.trim())) {
            order.markPaymentFailed();
            throw new IllegalArgumentException("Unsupported payment method; only CASH is supported");
        }
        if (amountTendered == null || amountTendered.compareTo(BigDecimal.ZERO) <= 0) {
            order.markPaymentFailed();
            throw new IllegalArgumentException("Payment amount must be greater than zero");
        }

        BigDecimal amountDue = order.getFinalBill();
        if (amountTendered.compareTo(amountDue) < 0) {
            order.markPaymentFailed();
            throw new IllegalArgumentException("Insufficient cash tendered for the final bill");
        }

        BigDecimal change = amountTendered.subtract(amountDue).setScale(2, RoundingMode.HALF_UP);
        Payment payment = new Payment(Payment.CASH, amountDue, amountTendered, change, Payment.PAID);
        order.recordPayment(payment);
        return payment;
    }
}
