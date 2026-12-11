package org.example.service;

import java.math.BigDecimal;
import java.util.List;
import org.example.domain.DeliveryAddress;
import org.example.domain.DeliveryDriver;
import org.example.domain.MenuItem;
import org.example.domain.Order;
import org.example.domain.OrderItem;
import org.example.domain.Restaurant;
import org.example.domain.User;
import org.example.notification.NotificationService;
import org.example.repository.DriverRepository;
import org.example.repository.InMemoryDriverRepository;
import org.example.repository.InMemoryOrderRepository;
import org.example.repository.OrderRepository;
import org.example.strategy.FastestDriverStrategy;
import org.example.strategy.NearestDriverStrategy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class DeliveryServiceTest {

    private User customer;
    private Restaurant restaurant;
    private MenuItem sandwich;
    private DeliveryAddress validAddress;

    @BeforeEach
    void setUp() {
        customer = new User("customer1", "demo123", User.CUSTOMER);
        sandwich = new MenuItem("Chicken Sandwich", new BigDecimal("8.50"), true);
        restaurant = new Restaurant("Open Kitchen", true, List.of(sandwich));
        validAddress = new DeliveryAddress("12 Main Street", "DEFAULT");
    }

    private Order createSampleOrder(OrderService orderService) {
        return orderService.placeOrder(
                customer,
                restaurant,
                validAddress,
                List.of(new OrderItem(sandwich, 2))
        );
    }

    @Test
    void assignsAvailableDriverMarksBusyAndRecordsOnOrder() {
        OrderService orderService = new OrderService();
        Order order = createSampleOrder(orderService);
        DeliveryDriver driver = new DeliveryDriver("Ali", 2.0, 30.0);
        DeliveryService deliveryService = new DeliveryService(
                List.of(driver),
                new NearestDriverStrategy()
        );

        deliveryService.assignDriver(order, driver);

        assertEquals(DeliveryDriver.BUSY, driver.getStatus());
        assertFalse(driver.isAvailable());
        assertSame(driver, order.getAssignedDriver());
    }

    @Test
    void rejectsAssigningBusyDriver() {
        OrderService orderService = new OrderService();
        Order firstOrder = createSampleOrder(orderService);
        Order secondOrder = createSampleOrder(orderService);
        DeliveryDriver driver = new DeliveryDriver("Ali", 2.0, 30.0);
        DeliveryService deliveryService = new DeliveryService(
                List.of(driver),
                new NearestDriverStrategy()
        );

        deliveryService.assignDriver(firstOrder, driver);

        assertThrows(
                IllegalStateException.class,
                () -> deliveryService.assignDriver(secondOrder, driver)
        );
    }

    @Test
    void failedAssignmentToCancelledOrderDoesNotMakeDriverBusy() {
        OrderService orderService = new OrderService();
        Order order = createSampleOrder(orderService);
        orderService.cancelOrder(order);

        DeliveryDriver driver = new DeliveryDriver("Ali", 2.0, 30.0);
        DeliveryService deliveryService = new DeliveryService(
                List.of(driver), new NearestDriverStrategy()
        );

        assertThrows(IllegalStateException.class, () -> deliveryService.assignDriver(order, driver));
        assertTrue(driver.isAvailable());
        assertEquals(DeliveryDriver.AVAILABLE, driver.getStatus());
        assertNull(order.getAssignedDriver());
    }

    @Test
    void rejectsReassignmentWithoutMakingAnotherDriverBusy() {
        OrderService orderService = new OrderService();
        Order order = createSampleOrder(orderService);
        DeliveryDriver first = new DeliveryDriver("Ali", 1.0, 30.0);
        DeliveryDriver second = new DeliveryDriver("Sara", 2.0, 40.0);
        DeliveryService deliveryService = new DeliveryService(
                List.of(first, second), new NearestDriverStrategy()
        );

        deliveryService.assignDriver(order, first);
        assertThrows(IllegalStateException.class, () -> deliveryService.assignDriver(order, second));
        assertSame(first, order.getAssignedDriver());
        assertTrue(second.isAvailable());
    }

    @Test
    void nearestDriverStrategySelectsClosestAvailableDriver() {
        OrderService orderService = new OrderService();
        Order order = createSampleOrder(orderService);
        DeliveryDriver busyClosest = new DeliveryDriver("BusyDan", DeliveryDriver.BUSY, 0.5, 40.0);
        DeliveryDriver nearDriver = new DeliveryDriver("Ali", 1.5, 20.0);
        DeliveryDriver farFastDriver = new DeliveryDriver("Sara", 4.0, 60.0);

        DeliveryService deliveryService = new DeliveryService(
                List.of(busyClosest, nearDriver, farFastDriver),
                new NearestDriverStrategy()
        );

        DeliveryDriver assigned = deliveryService.assignDriver(order);

        assertSame(nearDriver, assigned);
        assertEquals(DeliveryDriver.BUSY, nearDriver.getStatus());
        assertSame(nearDriver, order.getAssignedDriver());
    }

    @Test
    void fastestDriverStrategySelectsFastestArrivingAvailableDriver() {
        OrderService orderService = new OrderService();
        Order order = createSampleOrder(orderService);
        DeliveryDriver slowNearDriver = new DeliveryDriver("Ali", 3.0, 15.0);
        DeliveryDriver fastDriver = new DeliveryDriver("Sara", 4.0, 60.0);

        DeliveryService deliveryService = new DeliveryService(
                List.of(slowNearDriver, fastDriver),
                new FastestDriverStrategy()
        );

        DeliveryDriver assigned = deliveryService.assignDriver(order);

        assertSame(fastDriver, assigned);
        assertEquals(DeliveryDriver.BUSY, fastDriver.getStatus());
        assertSame(fastDriver, order.getAssignedDriver());
    }

    @Test
    void supportsSwitchingDriverSelectionStrategyAtRuntime() {
        OrderService orderService = new OrderService();
        Order firstOrder = createSampleOrder(orderService);
        Order secondOrder = createSampleOrder(orderService);
        DeliveryDriver nearSlow = new DeliveryDriver("Ali", 2.0, 15.0);
        DeliveryDriver midFast = new DeliveryDriver("Sara", 3.0, 60.0);
        DeliveryDriver farMedium = new DeliveryDriver("Omar", 5.0, 30.0);

        DeliveryService deliveryService = new DeliveryService(
                List.of(nearSlow, midFast, farMedium),
                new NearestDriverStrategy()
        );

        assertSame(nearSlow, deliveryService.assignDriver(firstOrder));

        deliveryService.setSelectionStrategy(new FastestDriverStrategy());
        assertSame(midFast, deliveryService.assignDriver(secondOrder));
    }

    @Test
    void rejectsDriverAssignmentWhenNoDriverIsAvailable() {
        OrderService orderService = new OrderService();
        Order order = createSampleOrder(orderService);
        DeliveryDriver busyDriver = new DeliveryDriver("Ali", DeliveryDriver.BUSY, 1.0, 30.0);
        DeliveryService deliveryService = new DeliveryService(
                List.of(busyDriver),
                new NearestDriverStrategy()
        );

        assertThrows(
                IllegalStateException.class,
                () -> deliveryService.assignDriver(order)
        );
    }

    @Test
    void sendsOrderStatusNotificationsUsingMockNotificationService() {
        NotificationService notificationService = mock(NotificationService.class);
        OrderService orderService = new OrderService(notificationService);

        Order order = createSampleOrder(orderService);
        verify(notificationService).sendNotification("customer1", "Order status updated to PENDING");
        verify(notificationService).sendNotification("Open Kitchen", "Order for customer1 is now PENDING");

        orderService.startPreparing(order);
        verify(notificationService).sendNotification("customer1", "Order status updated to PREPARING");
        verify(notificationService).sendNotification("Open Kitchen", "Order for customer1 is now PREPARING");
    }

    @Test
    void sendsCancelNotificationUsingMockNotificationService() {
        NotificationService notificationService = mock(NotificationService.class);
        OrderService orderService = new OrderService(notificationService);

        Order order = createSampleOrder(orderService);
        orderService.cancelOrder(order);

        verify(notificationService).sendNotification("customer1", "Order status updated to CANCELLED");
        verify(notificationService).sendNotification("Open Kitchen", "Order for customer1 is now CANCELLED");
    }

    @Test
    void notifiesCustomerAndDriverThroughDeliveryLifecycle() {
        NotificationService notificationService = mock(NotificationService.class);
        OrderService orderService = new OrderService(notificationService);
        Order order = createSampleOrder(orderService);
        orderService.startPreparing(order);

        DeliveryDriver driver = new DeliveryDriver("Sara", 2.0, 40.0);
        DeliveryService deliveryService = new DeliveryService(
                List.of(driver),
                new NearestDriverStrategy(),
                notificationService
        );

        deliveryService.assignDriver(order);
        verify(notificationService).sendNotification(
                "customer1",
                "Driver Sara has been assigned to your order"
        );
        verify(notificationService).sendNotification(
                "Sara",
                "Assigned pickup from Open Kitchen"
        );

        orderService.updateOrderStatus(order, Order.READY);
        deliveryService.markOutForDelivery(order);
        assertEquals(Order.OUT_FOR_DELIVERY, order.getStatus());
        verify(notificationService).sendNotification(
                "customer1",
                "Your order is out for delivery"
        );

        deliveryService.markDelivered(order);
        assertEquals(Order.DELIVERED, order.getStatus());
        assertTrue(driver.isAvailable());
        verify(notificationService).sendNotification(
                "customer1",
                "Your order has been delivered"
        );
    }

    @Test
    void rejectsOutForDeliveryWithoutAssignedDriverAndDeliveredBeforeDispatch() {
        OrderService orderService = new OrderService();
        Order order = createSampleOrder(orderService);
        DeliveryDriver driver = new DeliveryDriver("Ali", 1.5, 30.0);
        DeliveryService deliveryService = new DeliveryService(
                List.of(driver),
                new NearestDriverStrategy()
        );

        assertThrows(IllegalStateException.class, () -> deliveryService.markOutForDelivery(order));
        deliveryService.assignDriver(order);
        assertThrows(IllegalStateException.class, () -> deliveryService.markDelivered(order));
    }

    @Test
    void rejectsOutForDeliveryBeforeOrderIsReady() {
        OrderService orderService = new OrderService();
        Order order = createSampleOrder(orderService);
        DeliveryDriver driver = new DeliveryDriver("Ali", 1.5, 30.0);
        DeliveryService deliveryService = new DeliveryService(
                List.of(driver),
                new NearestDriverStrategy()
        );
        deliveryService.assignDriver(order);

        assertThrows(IllegalStateException.class, () -> deliveryService.markOutForDelivery(order));
        assertEquals(Order.PENDING, order.getStatus());

        orderService.updateOrderStatus(order, Order.CONFIRMED);
        orderService.updateOrderStatus(order, Order.PREPARING);
        assertThrows(IllegalStateException.class, () -> deliveryService.markOutForDelivery(order));

        orderService.updateOrderStatus(order, Order.READY);
        deliveryService.markOutForDelivery(order);
        assertEquals(Order.OUT_FOR_DELIVERY, order.getStatus());
    }

    @Test
    void repositoriesPersistOrdersAndAvailableDrivers() {
        OrderRepository orderRepository = new InMemoryOrderRepository();
        OrderService orderService = new OrderService(orderRepository);
        Order order = createSampleOrder(orderService);

        assertEquals(1, orderRepository.findAll().size());
        assertEquals(List.of(order), orderRepository.findByCustomer(customer));

        DeliveryDriver available = new DeliveryDriver("Ali", 1.0, 25.0);
        DeliveryDriver busy = new DeliveryDriver("Sara", DeliveryDriver.BUSY, 2.0, 35.0);
        DriverRepository driverRepository = new InMemoryDriverRepository(List.of(available, busy));

        assertEquals(2, driverRepository.findAll().size());
        assertEquals(List.of(available), driverRepository.findAvailableDrivers());
    }
}
