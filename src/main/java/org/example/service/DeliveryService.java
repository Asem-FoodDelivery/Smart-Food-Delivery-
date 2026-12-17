package org.example.service;

import java.util.ArrayList;
import java.util.List;
import org.example.domain.DeliveryDriver;
import org.example.domain.Order;
import org.example.notification.CustomerNotificationObserver;
import org.example.notification.DriverNotificationObserver;
import org.example.notification.NotificationService;
import org.example.notification.OrderObserver;
import org.example.notification.RestaurantNotificationObserver;
import org.example.repository.DriverRepository;
import org.example.repository.InMemoryDriverRepository;
import org.example.strategy.DriverSelectionStrategy;

public class DeliveryService {
    private final DriverRepository driverRepository;
    private DriverSelectionStrategy selectionStrategy;
    private final List<OrderObserver> observers = new ArrayList<>();

    public DeliveryService(DriverRepository driverRepository, DriverSelectionStrategy selectionStrategy) {
        if (driverRepository == null) {
            throw new IllegalArgumentException("Driver repository is required");
        }
        if (selectionStrategy == null) {
            throw new IllegalArgumentException("Driver selection strategy is required");
        }
        this.driverRepository = driverRepository;
        this.selectionStrategy = selectionStrategy;
    }

    public DeliveryService(
            DriverRepository driverRepository,
            DriverSelectionStrategy selectionStrategy,
            NotificationService notificationService
    ) {
        this(driverRepository, selectionStrategy);
        if (notificationService == null) {
            throw new IllegalArgumentException("Notification service is required");
        }
        addObserver(new CustomerNotificationObserver(notificationService));
        addObserver(new RestaurantNotificationObserver(notificationService));
        addObserver(new DriverNotificationObserver(notificationService));
    }

    public DeliveryService(List<DeliveryDriver> drivers, DriverSelectionStrategy selectionStrategy) {
        this(new InMemoryDriverRepository(drivers), selectionStrategy);
    }

    public DeliveryService(
            List<DeliveryDriver> drivers,
            DriverSelectionStrategy selectionStrategy,
            NotificationService notificationService
    ) {
        this(new InMemoryDriverRepository(drivers), selectionStrategy, notificationService);
    }

    public void addObserver(OrderObserver observer) {
        if (observer == null) {
            throw new IllegalArgumentException("Observer is required");
        }
        observers.add(observer);
    }

    public void removeObserver(OrderObserver observer) {
        observers.remove(observer);
    }

    public void setSelectionStrategy(DriverSelectionStrategy selectionStrategy) {
        if (selectionStrategy == null) {
            throw new IllegalArgumentException("Driver selection strategy is required");
        }
        this.selectionStrategy = selectionStrategy;
    }

    public DriverSelectionStrategy getSelectionStrategy() {
        return selectionStrategy;
    }

    public void assignDriver(Order order, DeliveryDriver driver) {
        if (order == null) {
            throw new IllegalArgumentException("Order is required");
        }
        if (driver == null) {
            throw new IllegalArgumentException("Driver is required");
        }
        if (!driver.isAvailable()) {
            throw new IllegalStateException("Only available drivers can be assigned");
        }
        if (!driver.canDeliver(order)) {
            throw new IllegalArgumentException("Driver is not eligible for this order");
        }

        // Validate and attach the driver before marking them busy. If the order
        // is cancelled, delivered, or already assigned, a rejected assignment
        // must not take the available driver out of circulation.
        order.assignDriver(driver);
        driver.markBusy();
        driverRepository.save(driver);
        notifyObservers(order, OrderObserver.EVENT_DRIVER_ASSIGNED);
    }

    public DeliveryDriver assignDriver(Order order) {
        if (order == null) {
            throw new IllegalArgumentException("Order is required");
        }

        DeliveryDriver selectedDriver = selectionStrategy
                .selectDriver(driverRepository.findAll(), order)
                .orElseThrow(() -> new IllegalStateException("No available driver found for this order"));

        assignDriver(order, selectedDriver);
        return selectedDriver;
    }

    public void markOutForDelivery(Order order) {
        if (order == null) {
            throw new IllegalArgumentException("Order is required");
        }
        order.markOutForDelivery();
        notifyObservers(order, OrderObserver.EVENT_STATUS_CHANGED);
    }

    public void markDelivered(Order order) {
        if (order == null) {
            throw new IllegalArgumentException("Order is required");
        }
        order.markDelivered();
        if (order.getAssignedDriver() != null) {
            order.getAssignedDriver().markAvailable();
        }
        notifyObservers(order, OrderObserver.EVENT_STATUS_CHANGED);
    }

    private void notifyObservers(Order order, String eventType) {
        for (OrderObserver observer : observers) {
            observer.onOrderEvent(order, eventType);
        }
    }
}
