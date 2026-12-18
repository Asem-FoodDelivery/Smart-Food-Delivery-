package org.example.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import org.example.service.TimeService;

public class Order {
    public static final String PENDING = "PENDING";
    public static final String CONFIRMED = "CONFIRMED";
    public static final String PREPARING = "PREPARING";
    public static final String READY = "READY";
    public static final String OUT_FOR_DELIVERY = "OUT_FOR_DELIVERY";
    public static final String DELIVERED = "DELIVERED";
    public static final String CANCELLED = "CANCELLED";

    public static final String TYPE_STANDARD = "STANDARD";
    public static final String TYPE_EXPRESS = "EXPRESS";
    public static final String TYPE_SCHEDULED = "SCHEDULED";

    private final User customer;
    private final Restaurant restaurant;
    private final DeliveryAddress deliveryAddress;
    private final List<OrderItem> items;
    private String status;
    private DeliveryDriver assignedDriver;
    private BigDecimal deliveryFee;
    private BigDecimal discountAmount;
    private BigDecimal finalBill;
    private String paymentStatus;
    private Payment payment;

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
        this.deliveryFee = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        this.discountAmount = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        this.finalBill = null;
        this.paymentStatus = Payment.UNPAID;
    }

    public String getOrderType() {
        return TYPE_STANDARD;
    }

    public void validateOrderRules(TimeService timeService) {
        // Standard orders have no additional rules.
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

    public double getDeliveryDistanceKm() {
        if (deliveryAddress == null) {
            return 0.0;
        }
        return deliveryAddress.getDistanceKm();
    }

    public List<OrderItem> getItems() {
        return items;
    }

    public int getTotalItemCount() {
        int totalCount = 0;

        for (OrderItem item : items) {
            totalCount += item.getQuantity();
        }

        return totalCount;
    }

    public String getStatus() {
        return status;
    }

    public DeliveryDriver getAssignedDriver() {
        return assignedDriver;
    }

    public BigDecimal getDeliveryFee() {
        return deliveryFee;
    }

    public BigDecimal getDiscountAmount() {
        return discountAmount;
    }

    public BigDecimal getAdditionalDeliveryFee() {
        return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal getFinalBill() {
        if (finalBill != null) {
            return finalBill;
        }
        return getTotal()
                .add(deliveryFee)
                .add(getAdditionalDeliveryFee())
                .setScale(2, RoundingMode.HALF_UP);
    }

    public String getPaymentStatus() {
        return paymentStatus;
    }

    public Payment getPayment() {
        return payment;
    }

    public void setDeliveryFee(BigDecimal deliveryFee) {
        ensureModifiable();
        if (deliveryFee == null || deliveryFee.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Delivery fee cannot be negative");
        }
        this.deliveryFee = deliveryFee.setScale(2, RoundingMode.HALF_UP);
    }

    public void setDiscountAmount(BigDecimal discountAmount) {
        ensureModifiable();
        if (discountAmount == null || discountAmount.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Discount amount cannot be negative");
        }
        this.discountAmount = discountAmount.setScale(2, RoundingMode.HALF_UP);
    }

    public void setFinalBill(BigDecimal finalBill) {
        ensureModifiable();
        if (finalBill == null || finalBill.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Final bill cannot be negative");
        }
        this.finalBill = finalBill.setScale(2, RoundingMode.HALF_UP);
    }

    public void recordPayment(Payment payment) {
        ensureModifiable();
        if (payment == null) {
            throw new IllegalArgumentException("Payment is required");
        }
        this.payment = payment;
        this.paymentStatus = payment.getStatus();
    }

    public void markPaymentFailed() {
        this.paymentStatus = Payment.FAILED;
    }

    public void assignDriver(DeliveryDriver driver) {
        ensureModifiable();
        if (driver == null) {
            throw new IllegalArgumentException("Driver is required");
        }
        if (assignedDriver != null) {
            throw new IllegalStateException("Order already has an assigned driver");
        }
        this.assignedDriver = driver;
    }

    public void transitionTo(String nextStatus) {
        ensureModifiable();
        if (nextStatus == null || nextStatus.isBlank()) {
            throw new IllegalArgumentException("Target status is required");
        }
        if (!isValidNextStatus(this.status, nextStatus)) {
            throw new IllegalStateException(
                    "Invalid order status transition from " + this.status + " to " + nextStatus
            );
        }
        if (OUT_FOR_DELIVERY.equals(nextStatus) && assignedDriver == null) {
            throw new IllegalStateException("Cannot dispatch an order without an assigned driver");
        }
        this.status = nextStatus;
        if (DELIVERED.equals(nextStatus) && assignedDriver != null) {
            assignedDriver.markAvailable();
        }
    }

    private boolean isValidNextStatus(String current, String next) {
        if (PENDING.equals(current)) {
            return CONFIRMED.equals(next);
        }
        if (CONFIRMED.equals(current)) {
            return PREPARING.equals(next);
        }
        if (PREPARING.equals(current)) {
            return READY.equals(next);
        }
        if (READY.equals(current)) {
            return OUT_FOR_DELIVERY.equals(next);
        }
        if (OUT_FOR_DELIVERY.equals(current)) {
            return DELIVERED.equals(next);
        }
        return false;
    }

    public void markPreparing() {
        ensureModifiable();
        if (!PENDING.equals(status) && !CONFIRMED.equals(status)) {
            throw new IllegalStateException("Only pending or confirmed orders can be prepared");
        }
        status = PREPARING;
    }

    public void markCancelled() {
        ensureModifiable();
        if (!PENDING.equals(status)) {
            throw new IllegalStateException("Only pending orders can be cancelled");
        }
        status = CANCELLED;
    }

    public void markOutForDelivery() {
        ensureModifiable();
        if (!READY.equals(status)) {
            throw new IllegalStateException("Only ready orders can be out for delivery");
        }
        if (assignedDriver == null) {
            throw new IllegalStateException("Cannot mark order out for delivery without an assigned driver");
        }
        status = OUT_FOR_DELIVERY;
    }

    public void markDelivered() {
        ensureModifiable();
        if (!OUT_FOR_DELIVERY.equals(status)) {
            throw new IllegalStateException("Only orders out for delivery can be marked as delivered");
        }
        status = DELIVERED;
    }

    private void ensureModifiable() {
        if (DELIVERED.equals(status)) {
            throw new IllegalStateException("Delivered orders cannot be modified");
        }
        if (CANCELLED.equals(status)) {
            throw new IllegalStateException("Cancelled orders cannot be modified");
        }
    }

    public BigDecimal getTotal() {
        BigDecimal total = BigDecimal.ZERO;

        for (OrderItem item : items) {
            total = total.add(item.getSubtotal());
        }

        return total;
    }
}
