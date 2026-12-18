package org.example.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.example.domain.DeliveryAddress;
import org.example.domain.ExpressOrder;
import org.example.domain.MenuItem;
import org.example.domain.Order;
import org.example.domain.OrderItem;
import org.example.domain.Payment;
import org.example.domain.Restaurant;
import org.example.domain.ScheduledOrder;
import org.example.domain.StandardOrder;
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
    private TimeService timeService;
    private final List<OrderObserver> observers = new ArrayList<>();

    public OrderService() {
        this(new InMemoryOrderRepository(), new CashPaymentService(), new SystemTimeService());
    }

    public OrderService(OrderRepository orderRepository) {
        this(orderRepository, new CashPaymentService(), new SystemTimeService());
    }

    public OrderService(PaymentService paymentService) {
        this(new InMemoryOrderRepository(), paymentService, new SystemTimeService());
    }

    public OrderService(TimeService timeService) {
        this(new InMemoryOrderRepository(), new CashPaymentService(), timeService);
    }

    public OrderService(OrderRepository orderRepository, PaymentService paymentService) {
        this(orderRepository, paymentService, new SystemTimeService());
    }

    public OrderService(
            OrderRepository orderRepository,
            PaymentService paymentService,
            TimeService timeService
    ) {
        if (orderRepository == null) {
            throw new IllegalArgumentException("Order repository is required");
        }
        if (paymentService == null) {
            throw new IllegalArgumentException("Payment service is required");
        }
        if (timeService == null) {
            throw new IllegalArgumentException("Time service is required");
        }
        this.orderRepository = orderRepository;
        this.paymentService = paymentService;
        this.timeService = timeService;
    }

    public OrderService(NotificationService notificationService) {
        this(new InMemoryOrderRepository(), notificationService);
    }

    public OrderService(OrderRepository orderRepository, NotificationService notificationService) {
        this(orderRepository, new CashPaymentService(), new SystemTimeService());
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

    public void setTimeService(TimeService timeService) {
        if (timeService == null) {
            throw new IllegalArgumentException("Time service is required");
        }
        this.timeService = timeService;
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
        return placeStandardOrder(customer, restaurant, deliveryAddress, items);
    }

    public StandardOrder placeStandardOrder(
            User customer,
            Restaurant restaurant,
            DeliveryAddress deliveryAddress,
            List<OrderItem> items
    ) {
        validateOrderInputs(customer, restaurant, deliveryAddress, items);
        StandardOrder order = new StandardOrder(customer, restaurant, deliveryAddress, items);
        saveAndNotify(order);
        return order;
    }

    public ExpressOrder placeExpressOrder(
            User customer,
            Restaurant restaurant,
            DeliveryAddress deliveryAddress,
            List<OrderItem> items
    ) {
        return placeExpressOrder(customer, restaurant, deliveryAddress, items, ExpressOrder.DEFAULT_EXPRESS_FEE);
    }

    public ExpressOrder placeExpressOrder(
            User customer,
            Restaurant restaurant,
            DeliveryAddress deliveryAddress,
            List<OrderItem> items,
            BigDecimal expressFee
    ) {
        validateOrderInputs(customer, restaurant, deliveryAddress, items);
        ExpressOrder order = new ExpressOrder(customer, restaurant, deliveryAddress, items, expressFee);
        saveAndNotify(order);
        return order;
    }

    public ScheduledOrder placeScheduledOrder(
            User customer,
            Restaurant restaurant,
            DeliveryAddress deliveryAddress,
            List<OrderItem> items,
            LocalDateTime scheduledDeliveryTime
    ) {
        validateOrderInputs(customer, restaurant, deliveryAddress, items);
        ScheduledOrder order = new ScheduledOrder(
                customer,
                restaurant,
                deliveryAddress,
                items,
                scheduledDeliveryTime
        );
        saveAndNotify(order);
        return order;
    }

    private void validateOrderInputs(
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
        validateDeliveryAddress(deliveryAddress);
        if (!restaurant.getDeliveryZone().equalsIgnoreCase(deliveryAddress.getZone().trim())) {
            throw new IllegalArgumentException("Restaurant is outside the delivery zone");
        }
        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException("Order must contain at least one item");
        }

        for (OrderItem orderItem : items) {
            validateOrderItem(orderItem, restaurant);
        }
    }

    private void validateDeliveryAddress(DeliveryAddress deliveryAddress) {
        if (deliveryAddress == null
                || deliveryAddress.getStreet() == null
                || deliveryAddress.getStreet().isBlank()
                || deliveryAddress.getZone() == null
                || deliveryAddress.getZone().isBlank()) {
            throw new IllegalArgumentException("A valid delivery address is required");
        }
    }

    private void validateOrderItem(OrderItem orderItem, Restaurant restaurant) {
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

    private void saveAndNotify(Order order) {
        if (order.getTotal().compareTo(order.getRestaurant().getMinimumOrderValue()) < 0) {
            throw new IllegalArgumentException("Order total is below the minimum order value");
        }
        order.validateOrderRules(timeService);
        orderRepository.save(order);
        notifyObservers(order, OrderObserver.EVENT_STATUS_CHANGED);
    }

    protected void notifyObservers(Order order, String eventType) {
        for (OrderObserver observer : observers) {
            observer.onOrderEvent(order, eventType);
        }
    }
}
