package org.example.notification;

import org.example.domain.Order;

public class DriverNotificationObserver implements OrderObserver {
    private final NotificationService notificationService;

    public DriverNotificationObserver(NotificationService notificationService) {
        if (notificationService == null) {
            throw new IllegalArgumentException("Notification service is required");
        }
        this.notificationService = notificationService;
    }

    @Override
    public void onOrderEvent(Order order, String eventType) {
        if (order == null || order.getAssignedDriver() == null) {
            return;
        }
        String driverName = order.getAssignedDriver().getName();
        if (EVENT_DRIVER_ASSIGNED.equals(eventType)) {
            notificationService.sendNotification(
                    driverName,
                    "Assigned pickup from " + order.getRestaurant().getName()
            );
        } else if (EVENT_STATUS_CHANGED.equals(eventType)) {
            notificationService.sendNotification(
                    driverName,
                    "Assigned order status changed to " + order.getStatus()
            );
        }
    }
}
