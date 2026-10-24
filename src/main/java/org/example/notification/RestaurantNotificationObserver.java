package org.example.notification;

import org.example.domain.Order;

public class RestaurantNotificationObserver implements OrderObserver {
    private final NotificationService notificationService;

    public RestaurantNotificationObserver(NotificationService notificationService) {
        if (notificationService == null) {
            throw new IllegalArgumentException("Notification service is required");
        }
        this.notificationService = notificationService;
    }

    @Override
    public void onOrderEvent(Order order, String eventType) {
        if (order == null || order.getRestaurant() == null) {
            return;
        }
        if (EVENT_STATUS_CHANGED.equals(eventType)) {
            notificationService.sendNotification(
                    order.getRestaurant().getName(),
                    "Order for " + order.getCustomer().getUsername() + " is now " + order.getStatus()
            );
        }
    }
}
