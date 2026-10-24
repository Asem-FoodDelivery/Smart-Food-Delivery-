package org.example.notification;

import org.example.domain.Order;

public class CustomerNotificationObserver implements OrderObserver {
    private final NotificationService notificationService;

    public CustomerNotificationObserver(NotificationService notificationService) {
        if (notificationService == null) {
            throw new IllegalArgumentException("Notification service is required");
        }
        this.notificationService = notificationService;
    }

    @Override
    public void onOrderEvent(Order order, String eventType) {
        if (order == null || order.getCustomer() == null) {
            return;
        }
        String recipient = order.getCustomer().getUsername();
        if (EVENT_DRIVER_ASSIGNED.equals(eventType) && order.getAssignedDriver() != null) {
            notificationService.sendNotification(
                    recipient,
                    "Driver " + order.getAssignedDriver().getName() + " has been assigned to your order"
            );
            return;
        }

        if (Order.OUT_FOR_DELIVERY.equals(order.getStatus())) {
            notificationService.sendNotification(recipient, "Your order is out for delivery");
        } else if (Order.DELIVERED.equals(order.getStatus())) {
            notificationService.sendNotification(recipient, "Your order has been delivered");
        } else {
            notificationService.sendNotification(
                    recipient,
                    "Order status updated to " + order.getStatus()
            );
        }
    }
}
