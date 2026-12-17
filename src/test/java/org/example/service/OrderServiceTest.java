package org.example.service;

import java.math.BigDecimal;
import java.util.List;
import org.example.domain.DeliveryAddress;
import org.example.domain.MenuItem;
import org.example.domain.Order;
import org.example.domain.OrderItem;
import org.example.domain.Restaurant;
import org.example.domain.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class OrderServiceTest {

    private final OrderService orderService = new OrderService();
    private final DeliveryAddress validAddress = new DeliveryAddress("12 Main Street", "DEFAULT");

    @Test
    void placesOrderWithPendingStatusAndCorrectTotal() {
        User customer = new User("customer1", "demo123", User.CUSTOMER);
        MenuItem sandwich = new MenuItem("Chicken Sandwich", new BigDecimal("8.50"), true);
        MenuItem juice = new MenuItem("Juice", new BigDecimal("2.00"), true);
        Restaurant restaurant = new Restaurant("Open Kitchen", true, List.of(sandwich, juice));

        Order order = orderService.placeOrder(customer, restaurant, validAddress, List.of(
                new OrderItem(sandwich, 2),
                new OrderItem(juice, 1)
        ));

        assertEquals(Order.PENDING, order.getStatus());
        assertEquals(new BigDecimal("19.00"), order.getTotal());
        assertEquals(customer, order.getCustomer());
        assertEquals(restaurant, order.getRestaurant());
    }

    @Test
    void rejectsEmptyOrder() {
        User customer = new User("customer1", "demo123", User.CUSTOMER);
        Restaurant restaurant = new Restaurant("Open Kitchen", true);

        assertThrows(
                IllegalArgumentException.class,
                () -> orderService.placeOrder(customer, restaurant, validAddress, List.of())
        );
    }

    @Test
    void rejectsUnavailableMenuItem() {
        User customer = new User("customer1", "demo123", User.CUSTOMER);
        MenuItem unavailable = new MenuItem("Beef Burger", new BigDecimal("10.00"), false);
        Restaurant restaurant = new Restaurant("Open Kitchen", true, List.of(unavailable));

        assertThrows(
                IllegalArgumentException.class,
                () -> orderService.placeOrder(
                        customer,
                        restaurant,
                        validAddress,
                        List.of(new OrderItem(unavailable, 1))
                )
        );
    }

    @Test
    void rejectsZeroQuantity() {
        User customer = new User("customer1", "demo123", User.CUSTOMER);
        MenuItem sandwich = new MenuItem("Chicken Sandwich", new BigDecimal("8.50"), true);
        Restaurant restaurant = new Restaurant("Open Kitchen", true, List.of(sandwich));

        assertThrows(
                IllegalArgumentException.class,
                () -> orderService.placeOrder(
                        customer,
                        restaurant,
                        validAddress,
                        List.of(new OrderItem(sandwich, 0))
                )
        );
    }

    @Test
    void rejectsInvalidDeliveryAddress() {
        User customer = new User("customer1", "demo123", User.CUSTOMER);
        MenuItem sandwich = new MenuItem("Chicken Sandwich", new BigDecimal("8.50"), true);
        Restaurant restaurant = new Restaurant("Open Kitchen", true, List.of(sandwich));
        DeliveryAddress invalidAddress = new DeliveryAddress("  ", "DEFAULT");

        assertThrows(
                IllegalArgumentException.class,
                () -> orderService.placeOrder(
                        customer,
                        restaurant,
                        invalidAddress,
                        List.of(new OrderItem(sandwich, 1))
                )
        );
    }

    @ParameterizedTest
    @NullAndEmptySource
    void rejectsMissingDeliveryZone(String zone) {
        User customer = new User("customer1", "demo123", User.CUSTOMER);
        MenuItem sandwich = new MenuItem("Chicken Sandwich", new BigDecimal("8.50"), true);
        Restaurant restaurant = new Restaurant("Open Kitchen", true, List.of(sandwich));
        DeliveryAddress address = new DeliveryAddress("12 Main Street", zone);
        List<OrderItem> items = List.of(new OrderItem(sandwich, 1));

        IllegalArgumentException failure = assertThrows(IllegalArgumentException.class,
                () -> orderService.placeOrder(customer, restaurant, address, items));

        assertEquals("A valid delivery address is required", failure.getMessage());
    }

    @Test
    void rejectsMenuItemFromAnotherRestaurant() {
        User customer = new User("customer1", "demo123", User.CUSTOMER);
        MenuItem sandwich = new MenuItem("Chicken Sandwich", new BigDecimal("8.50"), true);
        MenuItem pizza = new MenuItem("Cheese Pizza", new BigDecimal("9.00"), true);
        Restaurant restaurant = new Restaurant("Open Kitchen", true, List.of(sandwich));
        List<OrderItem> items = List.of(new OrderItem(pizza, 1));

        IllegalArgumentException failure = assertThrows(IllegalArgumentException.class,
                () -> orderService.placeOrder(customer, restaurant, validAddress, items));

        assertEquals("Item does not belong to this restaurant", failure.getMessage());
    }

    @Test
    void rejectsAddressOutsideRestaurantDeliveryZone() {
        User customer = new User("customer1", "demo123", User.CUSTOMER);
        MenuItem sandwich = new MenuItem("Chicken Sandwich", new BigDecimal("8.50"), true);
        Restaurant restaurant = new Restaurant(
                "North Kitchen",
                true,
                List.of(sandwich),
                "NORTH",
                BigDecimal.ZERO
        );
        DeliveryAddress southAddress = new DeliveryAddress("12 Main Street", "SOUTH");

        assertThrows(
                IllegalArgumentException.class,
                () -> orderService.placeOrder(
                        customer,
                        restaurant,
                        southAddress,
                        List.of(new OrderItem(sandwich, 1))
                )
        );
    }

    @Test
    void rejectsOrderBelowMinimumValue() {
        User customer = new User("customer1", "demo123", User.CUSTOMER);
        MenuItem sandwich = new MenuItem("Chicken Sandwich", new BigDecimal("8.50"), true);
        Restaurant restaurant = new Restaurant(
                "Open Kitchen",
                true,
                List.of(sandwich),
                "DEFAULT",
                new BigDecimal("15.00")
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> orderService.placeOrder(
                        customer,
                        restaurant,
                        validAddress,
                        List.of(new OrderItem(sandwich, 1))
                )
        );
    }

    @Test
    void cancelsPendingOrder() {
        User customer = new User("customer1", "demo123", User.CUSTOMER);
        MenuItem sandwich = new MenuItem("Chicken Sandwich", new BigDecimal("8.50"), true);
        Restaurant restaurant = new Restaurant("Open Kitchen", true, List.of(sandwich));
        Order order = orderService.placeOrder(
                customer,
                restaurant,
                validAddress,
                List.of(new OrderItem(sandwich, 1))
        );

        orderService.cancelOrder(order);

        assertEquals(Order.CANCELLED, order.getStatus());
    }

    @Test
    void rejectsCancellationAfterOrderStartsPreparing() {
        User customer = new User("customer1", "demo123", User.CUSTOMER);
        MenuItem sandwich = new MenuItem("Chicken Sandwich", new BigDecimal("8.50"), true);
        Restaurant restaurant = new Restaurant("Open Kitchen", true, List.of(sandwich));
        Order order = orderService.placeOrder(
                customer,
                restaurant,
                validAddress,
                List.of(new OrderItem(sandwich, 1))
        );
        orderService.startPreparing(order);

        assertThrows(IllegalStateException.class, () -> orderService.cancelOrder(order));
        assertEquals(Order.PREPARING, order.getStatus());
    }
}
