package org.example.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.example.domain.BicycleDriver;
import org.example.domain.CarDriver;
import org.example.domain.DeliveryAddress;
import org.example.domain.DeliveryDriver;
import org.example.domain.ElectricVehicleDriver;
import org.example.domain.ExpressOrder;
import org.example.domain.MenuItem;
import org.example.domain.MotorcycleDriver;
import org.example.domain.Order;
import org.example.domain.OrderItem;
import org.example.domain.Restaurant;
import org.example.domain.ScheduledOrder;
import org.example.domain.StandardOrder;
import org.example.domain.User;
import org.example.notification.CustomerNotificationObserver;
import org.example.notification.NotificationService;
import org.example.strategy.FastestDriverStrategy;
import org.example.strategy.NearestDriverStrategy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class OrderAndDriverPolymorphismTest {

    private User customer;
    private MenuItem meal;
    private Restaurant restaurant;

    @BeforeEach
    void setUp() {
        customer = new User("customer1", "demo123", User.CUSTOMER);
        meal = new MenuItem("Grilled Chicken Platter", new BigDecimal("12.00"), true);
        restaurant = new Restaurant("Open Kitchen", true, List.of(meal));
    }

    @Test
    void standardOrderFollowsNormalDeliveryPolicies() {
        OrderService orderService = new OrderService();
        StandardOrder order = orderService.placeStandardOrder(
                customer,
                restaurant,
                new DeliveryAddress("10 Park Ave", "DEFAULT", 4.0),
                List.of(new OrderItem(meal, 2))
        );

        PricingService pricingService = new PricingService();
        BigDecimal finalBill = pricingService.calculateFinalBill(order);

        assertEquals(Order.TYPE_STANDARD, order.getOrderType());
        assertEquals(new BigDecimal("0.00"), order.getAdditionalDeliveryFee());
        assertEquals(new BigDecimal("4.00"), order.getDeliveryFee());
        assertEquals(new BigDecimal("28.00"), finalBill);
        assertNotNull(orderService.getOrderRepository());
    }

    @Test
    void expressOrderRequiresAdditionalDeliveryFeeAndIncludesItInFinalBill() {
        OrderService orderService = new OrderService();
        DeliveryAddress address = new DeliveryAddress("10 Park Ave", "DEFAULT", 4.0);
        List<OrderItem> items = List.of(new OrderItem(meal, 2));

        assertThrows(
                IllegalArgumentException.class,
                () -> orderService.placeExpressOrder(customer, restaurant, address, items, BigDecimal.ZERO)
        );
        assertThrows(
                IllegalArgumentException.class,
                () -> orderService.placeExpressOrder(customer, restaurant, address, items, new BigDecimal("-2.00"))
        );

        ExpressOrder defaultExpress = orderService.placeExpressOrder(customer, restaurant, address, items);
        assertEquals(ExpressOrder.DEFAULT_EXPRESS_FEE, defaultExpress.getAdditionalDeliveryFee());

        ExpressOrder customExpress = orderService.placeExpressOrder(
                customer,
                restaurant,
                address,
                items,
                new BigDecimal("6.50")
        );

        PricingService pricingService = new PricingService();
        BigDecimal finalBill = pricingService.calculateFinalBill(customExpress);

        assertEquals(Order.TYPE_EXPRESS, customExpress.getOrderType());
        assertEquals(new BigDecimal("6.50"), customExpress.getAdditionalDeliveryFee());
        assertEquals(new BigDecimal("10.50"), customExpress.getDeliveryFee());
        assertEquals(new BigDecimal("34.50"), finalBill);
    }

    @Test
    void scheduledOrderRequiresFutureDeliveryTimeUsingMockedTimeService() {
        TimeService timeService = mock(TimeService.class);
        LocalDateTime fixedNow = LocalDateTime.of(2026, 10, 24, 14, 0);
        when(timeService.now()).thenReturn(fixedNow);

        OrderService orderService = new OrderService(timeService);
        DeliveryAddress address = new DeliveryAddress("10 Park Ave", "DEFAULT", 3.0);
        List<OrderItem> items = List.of(new OrderItem(meal, 1));

        assertThrows(
                IllegalArgumentException.class,
                () -> orderService.placeScheduledOrder(customer, restaurant, address, items, fixedNow)
        );
        assertThrows(
                IllegalArgumentException.class,
                () -> orderService.placeScheduledOrder(customer, restaurant, address, items, fixedNow.minusHours(1))
        );
        assertThrows(
                IllegalArgumentException.class,
                () -> orderService.placeScheduledOrder(customer, restaurant, address, items, null)
        );

        LocalDateTime futureTime = fixedNow.plusHours(2);
        ScheduledOrder scheduledOrder = orderService.placeScheduledOrder(
                customer,
                restaurant,
                address,
                items,
                futureTime
        );

        assertEquals(Order.TYPE_SCHEDULED, scheduledOrder.getOrderType());
        assertEquals(futureTime, scheduledOrder.getScheduledDeliveryTime());
    }

    @Test
    void bicycleDriverEnforcesShortDistanceAndItemLimits() {
        OrderService orderService = new OrderService();
        BicycleDriver bicycleDriver = new BicycleDriver("Ali", 1.0);

        Order shortOrder = orderService.placeOrder(
                customer,
                restaurant,
                new DeliveryAddress("Near St", "DEFAULT", 3.5),
                List.of(new OrderItem(meal, 2))
        );
        Order farOrder = orderService.placeOrder(
                customer,
                restaurant,
                new DeliveryAddress("Far St", "DEFAULT", 8.0),
                List.of(new OrderItem(meal, 1))
        );

        assertEquals(DeliveryDriver.VEHICLE_BICYCLE, bicycleDriver.getVehicleType());
        assertEquals(BicycleDriver.DEFAULT_MAX_DISTANCE_KM, bicycleDriver.getMaxDistanceKm());
        assertEquals(BicycleDriver.DEFAULT_MAX_ITEMS, bicycleDriver.getMaxItems());
        assertTrue(bicycleDriver.canDeliver(shortOrder));
        assertFalse(bicycleDriver.canDeliver(farOrder));
        assertFalse(bicycleDriver.canDeliver(null));
    }

    @Test
    void motorcycleDriverSupportsMediumDistanceButRejectsLongOrLargeOrders() {
        OrderService orderService = new OrderService();
        MotorcycleDriver motorcycleDriver = new MotorcycleDriver("Sara", 2.0);

        Order mediumDistanceOrder = orderService.placeOrder(
                customer,
                restaurant,
                new DeliveryAddress("Midtown Ave", "DEFAULT", 12.0),
                List.of(new OrderItem(meal, 4))
        );
        Order longDistanceOrder = orderService.placeOrder(
                customer,
                restaurant,
                new DeliveryAddress("Highway Rd", "DEFAULT", 20.0),
                List.of(new OrderItem(meal, 2))
        );
        Order largeCateringOrder = orderService.placeOrder(
                customer,
                restaurant,
                new DeliveryAddress("Midtown Ave", "DEFAULT", 6.0),
                List.of(new OrderItem(meal, 15))
        );

        assertEquals(DeliveryDriver.VEHICLE_MOTORCYCLE, motorcycleDriver.getVehicleType());
        assertEquals(MotorcycleDriver.DEFAULT_MAX_DISTANCE_KM, motorcycleDriver.getMaxDistanceKm());
        assertEquals(MotorcycleDriver.DEFAULT_MAX_ITEMS, motorcycleDriver.getMaxItems());
        assertTrue(motorcycleDriver.canDeliver(mediumDistanceOrder));
        assertFalse(motorcycleDriver.canDeliver(longDistanceOrder));
        assertFalse(motorcycleDriver.canDeliver(largeCateringOrder));
    }

    @Test
    void carDriverSupportsLargerOrdersAndLongerDistances() {
        OrderService orderService = new OrderService();
        CarDriver carDriver = new CarDriver("Omar", 3.5);

        Order largeOrder = orderService.placeOrder(
                customer,
                restaurant,
                new DeliveryAddress("Corporate Blvd", "DEFAULT", 22.0),
                List.of(new OrderItem(meal, 20))
        );

        assertEquals(DeliveryDriver.VEHICLE_CAR, carDriver.getVehicleType());
        assertEquals(CarDriver.DEFAULT_MAX_DISTANCE_KM, carDriver.getMaxDistanceKm());
        assertEquals(CarDriver.DEFAULT_MAX_ITEMS, carDriver.getMaxItems());
        assertTrue(carDriver.canDeliver(largeOrder));
    }

    @Test
    void electricVehicleDriverRequiresSufficientBatteryAndRange() {
        OrderService orderService = new OrderService();
        Order tenKmOrder = orderService.placeOrder(
                customer,
                restaurant,
                new DeliveryAddress("Green Way", "DEFAULT", 10.0),
                List.of(new OrderItem(meal, 2))
        );

        ElectricVehicleDriver chargedEv = new ElectricVehicleDriver("Lina", 2.0, 45.0, 75.0, 30.0);
        ElectricVehicleDriver lowBatteryEv = new ElectricVehicleDriver("Zaid", 1.0, 45.0, 10.0, 20.0);
        ElectricVehicleDriver shortRangeEv = new ElectricVehicleDriver("Noor", 1.0, 45.0, 40.0, 6.0);

        assertEquals(DeliveryDriver.VEHICLE_ELECTRIC, chargedEv.getVehicleType());
        assertEquals(75.0, chargedEv.getBatteryPercentage());
        assertEquals(30.0, chargedEv.getAvailableRangeKm());
        assertTrue(chargedEv.canDeliver(tenKmOrder));
        assertFalse(lowBatteryEv.canDeliver(tenKmOrder));
        assertFalse(shortRangeEv.canDeliver(tenKmOrder));
        assertThrows(
                IllegalArgumentException.class,
                () -> new ElectricVehicleDriver("InvalidEv", 1.0, 120.0)
        );
    }

    @Test
    void deliveryServicePolymorphicallySelectsOnlyEligibleDriversAcrossVehicleTypes() {
        OrderService orderService = new OrderService();
        CustomerNotificationObserver observer = new CustomerNotificationObserver(mock(NotificationService.class));
        orderService.addObserver(observer);
        orderService.removeObserver(observer);

        BicycleDriver closestBike = new BicycleDriver("BikeAli", 0.5);
        ElectricVehicleDriver lowBatteryEv = new ElectricVehicleDriver("LowEv", 0.8, 10.0);
        MotorcycleDriver midMotorcycle = new MotorcycleDriver("MotoSara", 2.0);
        CarDriver farCar = new CarDriver("CarOmar", 4.5);

        DeliveryService deliveryService = new DeliveryService(
                List.of(closestBike, lowBatteryEv, midMotorcycle, farCar),
                new NearestDriverStrategy()
        );
        deliveryService.addObserver(observer);
        deliveryService.removeObserver(observer);

        Order mediumTenKmOrder = orderService.placeOrder(
                customer,
                restaurant,
                new DeliveryAddress("Suburb St", "DEFAULT", 10.0),
                List.of(new OrderItem(meal, 3))
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> deliveryService.assignDriver(mediumTenKmOrder, closestBike)
        );

        DeliveryDriver assignedForMedium = deliveryService.assignDriver(mediumTenKmOrder);
        assertSame(midMotorcycle, assignedForMedium);

        Order largeTwentyItemOrder = orderService.placeOrder(
                customer,
                restaurant,
                new DeliveryAddress("Event Hall", "DEFAULT", 4.0),
                List.of(new OrderItem(meal, 20))
        );

        deliveryService.setSelectionStrategy(new FastestDriverStrategy());
        assertEquals(FastestDriverStrategy.class, deliveryService.getSelectionStrategy().getClass());
        DeliveryDriver assignedForLarge = deliveryService.assignDriver(largeTwentyItemOrder);
        assertSame(farCar, assignedForLarge);
    }
}
