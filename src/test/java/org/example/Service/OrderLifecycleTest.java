package org.example.Service;

import java.math.BigDecimal;
import java.util.List;
import org.example.domain.DeliveryAddress;
import org.example.domain.DeliveryDriver;
import org.example.domain.MenuItem;
import org.example.domain.Order;
import org.example.domain.OrderItem;
import org.example.domain.Payment;
import org.example.domain.Restaurant;
import org.example.domain.User;
import org.example.notification.NotificationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class OrderLifecycleTest {

    private User customer;
    private Restaurant restaurant;
    private MenuItem pizza;
    private DeliveryAddress address;

    @BeforeEach
    void setUp() {
        customer = new User("customer1", "demo123", User.CUSTOMER);
        pizza = new MenuItem("Margherita Pizza", new BigDecimal("12.00"), true);
        restaurant = new Restaurant("Open Kitchen", true, List.of(pizza));
        address = new DeliveryAddress("10 Oak Street", "DEFAULT", 4.0);
    }

    private Order placeOrder(OrderService orderService) {
        return orderService.placeOrder(
                customer,
                restaurant,
                address,
                List.of(new OrderItem(pizza, 1))
        );
    }

    @Test
    void acceptsFullValidOrderLifecycleTransitionsAndFreesDriverOnDelivery() {
        NotificationService notificationService = mock(NotificationService.class);
        OrderService orderService = new OrderService(notificationService);
        Order order = placeOrder(orderService);

        DeliveryDriver driver = new DeliveryDriver("Ali", 1.5, 30.0);
        driver.markBusy();
        order.assignDriver(driver);

        assertEquals(Order.PENDING, order.getStatus());

        orderService.updateOrderStatus(order, Order.CONFIRMED);
        assertEquals(Order.CONFIRMED, order.getStatus());

        orderService.updateOrderStatus(order, Order.PREPARING);
        assertEquals(Order.PREPARING, order.getStatus());

        orderService.updateOrderStatus(order, Order.READY);
        assertEquals(Order.READY, order.getStatus());

        orderService.updateOrderStatus(order, Order.OUT_FOR_DELIVERY);
        assertEquals(Order.OUT_FOR_DELIVERY, order.getStatus());
        verify(notificationService).sendNotification("customer1", "Your order is out for delivery");

        orderService.updateOrderStatus(order, Order.DELIVERED);
        assertEquals(Order.DELIVERED, order.getStatus());
        assertTrue(driver.isAvailable());
        verify(notificationService).sendNotification("customer1", "Your order has been delivered");
    }

    @Test
    void rejectsInvalidTransitionsFromPending() {
        OrderService orderService = new OrderService();
        Order order = placeOrder(orderService);

        assertThrows(IllegalStateException.class, () -> orderService.updateOrderStatus(order, Order.PREPARING));
        assertThrows(IllegalStateException.class, () -> orderService.updateOrderStatus(order, Order.READY));
        assertThrows(IllegalStateException.class, () -> orderService.updateOrderStatus(order, Order.OUT_FOR_DELIVERY));
        assertThrows(IllegalStateException.class, () -> orderService.updateOrderStatus(order, Order.DELIVERED));
        assertThrows(IllegalStateException.class, () -> orderService.updateOrderStatus(order, "UNKNOWN"));
        assertEquals(Order.PENDING, order.getStatus());
    }

    @Test
    void rejectsOutForDeliveryWithoutAnAssignedDriver() {
        OrderService orderService = new OrderService();
        Order order = placeOrder(orderService);
        orderService.updateOrderStatus(order, Order.CONFIRMED);
        orderService.updateOrderStatus(order, Order.PREPARING);
        orderService.updateOrderStatus(order, Order.READY);

        assertThrows(IllegalStateException.class,
                () -> orderService.updateOrderStatus(order, Order.OUT_FOR_DELIVERY));
        assertEquals(Order.READY, order.getStatus());
    }

    @ParameterizedTest
    @NullAndEmptySource
    void rejectsMissingTargetStatus(String status) {
        OrderService orderService = new OrderService();
        Order order = placeOrder(orderService);

        IllegalArgumentException failure = assertThrows(IllegalArgumentException.class,
                () -> orderService.updateOrderStatus(order, status));

        assertEquals("Target status is required", failure.getMessage());
        assertEquals(Order.PENDING, order.getStatus());
    }

    @Test
    void cancelledOrderCannotBeConfirmed() {
        OrderService orderService = new OrderService();
        Order order = placeOrder(orderService);
        orderService.cancelOrder(order);

        assertThrows(IllegalStateException.class, () -> orderService.updateOrderStatus(order, Order.CONFIRMED));
        assertEquals(Order.CANCELLED, order.getStatus());
    }

    @Test
    void rejectsBackwardAndSkippedStateTransitions() {
        OrderService orderService = new OrderService();
        Order order = placeOrder(orderService);

        orderService.updateOrderStatus(order, Order.CONFIRMED);
        assertThrows(IllegalStateException.class, () -> orderService.updateOrderStatus(order, Order.READY));
        assertThrows(IllegalStateException.class, () -> orderService.updateOrderStatus(order, Order.PENDING));

        orderService.updateOrderStatus(order, Order.PREPARING);
        assertThrows(IllegalStateException.class, () -> orderService.updateOrderStatus(order, Order.DELIVERED));
    }

    @Test
    void preventsAnyModificationToDeliveredOrders() {
        OrderService orderService = new OrderService();
        CashPaymentService cashPaymentService = new CashPaymentService();
        Order order = placeOrder(orderService);
        DeliveryDriver driver = new DeliveryDriver("Ali", 1.5, 30.0);
        driver.markBusy();
        order.assignDriver(driver);

        orderService.updateOrderStatus(order, Order.CONFIRMED);
        orderService.updateOrderStatus(order, Order.PREPARING);
        orderService.updateOrderStatus(order, Order.READY);
        orderService.updateOrderStatus(order, Order.OUT_FOR_DELIVERY);
        orderService.updateOrderStatus(order, Order.DELIVERED);

        assertThrows(IllegalStateException.class, () -> orderService.updateOrderStatus(order, Order.PENDING));
        assertThrows(IllegalStateException.class, () -> orderService.cancelOrder(order));
        assertThrows(IllegalStateException.class, () -> order.setDeliveryFee(new BigDecimal("3.00")));
        assertThrows(IllegalStateException.class, () -> order.setFinalBill(new BigDecimal("15.00")));
        assertThrows(
                IllegalStateException.class,
                () -> order.assignDriver(new DeliveryDriver("Sara", 2.0, 35.0))
        );
        assertThrows(
                IllegalStateException.class,
                () -> cashPaymentService.processPayment(order, Payment.CASH, new BigDecimal("20.00"))
        );
    }
}
