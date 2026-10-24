package org.example.notification;

import org.example.domain.Order;

public interface OrderObserver {
    String EVENT_STATUS_CHANGED = "STATUS_CHANGED";
    String EVENT_DRIVER_ASSIGNED = "DRIVER_ASSIGNED";

    void onOrderEvent(Order order, String eventType);
}
