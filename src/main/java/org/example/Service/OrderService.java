package org.example.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.example.domain.DeliveryAddress;
import org.example.domain.MenuItem;
import org.example.domain.Order;
import org.example.domain.OrderItem;
import org.example.domain.Payment;
import org.example.domain.Restaurant;
import org.example.domain.User;
import org.example.notification.CustomerNotificationObserver;
import org.example.notification.DriverNotificationObserver;
import org.example.notification.NotificationService;
import org.example.notification.OrderObserver;
import org.example.notification.RestaurantNotificationObserver;
import org.example.repository.InMemoryOrderRepository;
import org.example.repository.OrderRepository;

public class OrderService {
    private final OrderRepository orderRepository;
    private PaymentService paymentService;
    private final List<OrderObserver> observers = new ArrayList<>();

    public OrderService() {
        this(new InMemoryOrderRepository(), new CashPaymentService());
    }

    public OrderService(OrderRepository orderRepository) {
        this(orderRepository, new CashPaymentService());
    }

    public OrderService(PaymentService paymentService) {
        this(new InMemoryOrderRepository(), paymentService);
    }

    public OrderService(OrderRepository orderRepository, PaymentService paymentService) {
        if (orderRepository == null) {
            throw new IllegalArgumentException("Order repository is required");
        }
        if (paymentService == null) {
            throw new IllegalArgumentException("Payment service is required");
        }
        this.orderRepository = orderRepository;
        this.paymentService = paymentService;
    }

    public OrderService(NotificationService notificationService) {
        this(new InMemoryOrderRepository(), notificationService);
    }

    public OrderService(OrderRepository orderRepository, NotificationService notificationService) {
        this(orderRepository, new CashPaymentService());
        if (notificationService == null) {
            throw new IllegalArgumentException("Notification service is required");
        }
        addObserver(new CustomerNotificationObserver(notificationService));
        addObserver(new RestaurantNotificationObserver(notificationService));
        addObserver(new DriverNotificationObserver(notificationService));
    }

    public void setPaymentService(PaymentService paymentService) {
        if (paymentService == null) {
            throw new IllegalArgumentException("Payment service is required");
        }
        this.paymentService = paymentService;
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

    public OrderRepository getOrderRepository() {
        return orderRepository;
    }

    public void updateOrderStatus(Order order, String newStatus) {
        if (order == null) {
            throw new IllegalArgumentException("Order is required");
        }
        order.transitionTo(newStatus);
        notifyObservers(order, OrderObserver.EVENT_STATUS_CHANGED);
    }

    public Payment payOrder(Order order, String method, BigDecimal amountTendered) {
        if (order == null) {
            throw new IllegalArgumentException("Order is required");
        }
        return paymentService.processPayment(order, method, amountTendered);
    }

    public void cancelOrder(Order order) {
        if (order == null) {
            throw new IllegalArgumentException("Order is required");
        }
        order.markCancelled();
        notifyObservers(order, OrderObserver.EVENT_STATUS_CHANGED);
    }

    public void startPreparing(Order order) {
        if (order == null) {
            throw new IllegalArgumentException("Order is required");
        }
        order.markPreparing();
        notifyObservers(order, OrderObserver.EVENT_STATUS_CHANGED);
    }

    public Order placeOrder(
            User customer,
            Restaurant restaurant,
            DeliveryAddress deliveryAddress,
            List<OrderItem> items
    ) {
        if (customer == null) {
            throw new IllegalArgumentException("Customer is required");
        }
        if (restaurant == null) {
            throw new IllegalArgumentException("Restaurant is required");
        }
        if (!restaurant.isOpen()) {
            throw new IllegalArgumentException("Orders cannot be placed with a closed restaurant");
        }
        if (deliveryAddress == null
                || deliveryAddress.getStreet() == null
                || deliveryAddress.getStreet().isBlank()
                || deliveryAddress.getZone() == null
                || deliveryAddress.getZone().isBlank()) {
            throw new IllegalArgumentException("A valid delivery address is required");
        }
        if (!restaurant.getDeliveryZone().equalsIgnoreCase(deliveryAddress.getZone().trim())) {
            throw new IllegalArgumentException("Restaurant is outside the delivery zone");
        }
        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException("Order must contain at least one item");
        }

        for (OrderItem orderItem : items) {
            if (orderItem == null) {
                throw new IllegalArgumentException("Order item is required");
            }
            if (orderItem.getQuantity() <= 0) {
                throw new IllegalArgumentException("Quantity must be greater than zero");
            }

            MenuItem menuItem = orderItem.getMenuItem();
            if (menuItem == null || !restaurant.getMenuItems().contains(menuItem)) {
                throw new IllegalArgumentException("Item does not belong to this restaurant");
            }
            if (!menuItem.isAvailable()) {
                throw new IllegalArgumentException("Unavailable items cannot be ordered");
            }
        }

        Order order = new Order(customer, restaurant, deliveryAddress, items);
        if (order.getTotal().compareTo(restaurant.getMinimumOrderValue()) < 0) {
            throw new IllegalArgumentException("Order total is below the minimum order value");
        }

        orderRepository.save(order);
        notifyObservers(order, OrderObserver.EVENT_STATUS_CHANGED);
        return order;
    }

    protected void notifyObservers(Order order, String eventType) {
        for (OrderObserver observer : observers) {
            observer.onOrderEvent(order, eventType);
        }
    }
}
