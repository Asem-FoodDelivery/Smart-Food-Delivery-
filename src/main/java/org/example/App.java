package org.example;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Scanner;
import org.example.Service.AuthenticationService;
import org.example.Service.DeliveryService;
import org.example.Service.OrderService;
import org.example.Service.PricingService;
import org.example.Service.RestaurantCatalogService;
import org.example.Service.SystemTimeService;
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
import org.example.domain.Payment;
import org.example.domain.Restaurant;
import org.example.domain.User;
import org.example.notification.ConsoleNotificationService;
import org.example.notification.NotificationService;
import org.example.strategy.DriverSelectionStrategy;
import org.example.strategy.ExpressDeliveryPricingStrategy;
import org.example.strategy.FastestDriverStrategy;
import org.example.strategy.NearestDriverStrategy;
import org.example.strategy.NormalPricingStrategy;
import org.example.strategy.PeakHourPricingStrategy;
import org.example.strategy.PercentageDiscountStrategy;
import org.example.strategy.PricingStrategy;
import org.example.strategy.PromotionalPricingStrategy;

public class App {
    public static void main(String[] args) {
        List<User> users = List.of(
                new User("customer1", "demo123", User.CUSTOMER),
                new User("manager1", "demo456", User.MANAGER)
        );

        List<Restaurant> restaurants = List.of(
                new Restaurant("Open Kitchen", true, List.of(
                        new MenuItem("Chicken Sandwich", new BigDecimal("8.50"), true),
                        new MenuItem("Beef Burger", new BigDecimal("10.00"), false)
                )),
                new Restaurant("Closed Cafe", false, List.of(
                        new MenuItem("Cheese Pizza", new BigDecimal("9.00"), true)
                ))
        );

        List<DeliveryDriver> drivers = List.of(
                new BicycleDriver("Ali", 1.0),
                new MotorcycleDriver("Sara", 2.5),
                new CarDriver("Omar", 4.0),
                new ElectricVehicleDriver("Lina", 2.0, 80.0)
        );

        AuthenticationService authenticationService = new AuthenticationService(users);
        RestaurantCatalogService catalogService = new RestaurantCatalogService(restaurants);

        try (Scanner scanner = new Scanner(System.in)) {
            System.out.println("Smart Food Delivery");
            System.out.print("Username: ");
            String username = scanner.nextLine();
            System.out.print("Password: ");
            String password = scanner.nextLine();

            try {
                User loggedInUser = authenticationService.login(username, password);
                System.out.println("Login successful. Role: " + loggedInUser.getRole());
                displayCatalog(catalogService);
                if (User.CUSTOMER.equals(loggedInUser.getRole())) {
                    placeOrderFromConsole(scanner, loggedInUser, catalogService, drivers);
                }
            } catch (IllegalArgumentException exception) {
                System.out.println("Login failed: " + exception.getMessage());
            }
        }
    }

    private static void displayCatalog(RestaurantCatalogService catalogService) {
        List<Restaurant> openRestaurants = catalogService.getOpenRestaurants();

        System.out.println("\nAvailable restaurants:");
        for (int index = 0; index < openRestaurants.size(); index++) {
            Restaurant restaurant = openRestaurants.get(index);
            System.out.println((index + 1) + ". " + restaurant.getName());

            List<MenuItem> availableItems = catalogService.getAvailableMenuItems(restaurant);
            for (MenuItem item : availableItems) {
                System.out.println("  " + item.getName() + " - $" + item.getPrice());
            }
        }
    }

    private static void placeOrderFromConsole(
            Scanner scanner,
            User customer,
            RestaurantCatalogService catalogService,
            List<DeliveryDriver> drivers
    ) {
        List<Restaurant> restaurants = catalogService.getOpenRestaurants();
        System.out.print("\nEnter restaurant number to order from (0 to skip): ");
        int restaurantChoice = readNumber(scanner);
        if (restaurantChoice == 0) {
            return;
        }
        if (restaurantChoice < 1 || restaurantChoice > restaurants.size()) {
            System.out.println("Invalid restaurant choice.");
            return;
        }

        Restaurant restaurant = restaurants.get(restaurantChoice - 1);
        List<MenuItem> availableItems = catalogService.getAvailableMenuItems(restaurant);
        System.out.println("Available items at " + restaurant.getName() + ":");
        for (int index = 0; index < availableItems.size(); index++) {
            MenuItem item = availableItems.get(index);
            System.out.println((index + 1) + ". " + item.getName() + " - $" + item.getPrice());
        }

        System.out.print("Enter menu item number: ");
        int itemChoice = readNumber(scanner);
        if (itemChoice < 1 || itemChoice > availableItems.size()) {
            System.out.println("Invalid menu item choice.");
            return;
        }

        System.out.print("Enter quantity: ");
        int quantity = readNumber(scanner);
        System.out.print("Enter delivery street: ");
        String street = scanner.nextLine();
        System.out.print("Enter delivery zone (" + restaurant.getDeliveryZone() + "): ");
        String zone = scanner.nextLine();
        System.out.print("Enter delivery distance in km: ");
        double distanceKm = readDecimal(scanner);

        System.out.print("Select order type (1 = Standard, 2 = Express, 3 = Scheduled): ");
        int orderTypeChoice = readNumber(scanner);

        NotificationService notificationService = new ConsoleNotificationService();
        OrderService orderService = new OrderService(notificationService);
        DeliveryAddress address = new DeliveryAddress(street, zone, distanceKm);
        List<OrderItem> items = List.of(new OrderItem(availableItems.get(itemChoice - 1), quantity));

        try {
            Order order = createSelectedOrder(scanner, orderService, customer, restaurant, address, items, orderTypeChoice);
            System.out.println("Order placed (" + order.getOrderType() + "). Status: " + order.getStatus());

            PricingStrategy pricingStrategy = selectPricingStrategy(scanner);
            if (order instanceof ExpressOrder && pricingStrategy instanceof ExpressDeliveryPricingStrategy) {
                System.out.println("Express fee is already included in express orders.");
                pricingStrategy = new NormalPricingStrategy();
            }
            PricingService pricingService = new PricingService(pricingStrategy);
            pricingService.calculateFinalBill(order);
            System.out.println(pricingService.formatBillSummary(order));

            System.out.print("Cancel this pending order? (y/n): ");
            if (scanner.nextLine().trim().equalsIgnoreCase("y")) {
                orderService.cancelOrder(order);
                System.out.println("Order status: " + order.getStatus());
                return;
            }

            System.out.print("Enter cash amount tendered ($" + order.getFinalBill() + " due): ");
            BigDecimal tendered = new BigDecimal(String.valueOf(readDecimal(scanner)));
            Payment payment = orderService.payOrder(order, Payment.CASH, tendered);
            System.out.println("Payment status: " + payment.getStatus()
                    + " | Change: $" + payment.getChangeAmount());

            orderService.updateOrderStatus(order, Order.CONFIRMED);
            orderService.updateOrderStatus(order, Order.PREPARING);
            orderService.updateOrderStatus(order, Order.READY);

            System.out.print("Select driver strategy (1 = Nearest, 2 = Fastest): ");
            int strategyChoice = readNumber(scanner);
            DriverSelectionStrategy driverStrategy = (strategyChoice == 2)
                    ? new FastestDriverStrategy()
                    : new NearestDriverStrategy();

            DeliveryService deliveryService = new DeliveryService(drivers, driverStrategy, notificationService);
            DeliveryDriver assignedDriver = deliveryService.assignDriver(order);
            System.out.println("Assigned driver: " + assignedDriver.getName()
                    + " (" + assignedDriver.getVehicleType() + ")");

            orderService.updateOrderStatus(order, Order.OUT_FOR_DELIVERY);
            orderService.updateOrderStatus(order, Order.DELIVERED);
            System.out.println("Final order status: " + order.getStatus());
        } catch (IllegalArgumentException | IllegalStateException exception) {
            System.out.println("Could not complete order: " + exception.getMessage());
        }
    }

    private static Order createSelectedOrder(
            Scanner scanner,
            OrderService orderService,
            User customer,
            Restaurant restaurant,
            DeliveryAddress address,
            List<OrderItem> items,
            int orderTypeChoice
    ) {
        if (orderTypeChoice == 2) {
            return orderService.placeExpressOrder(customer, restaurant, address, items);
        }
        if (orderTypeChoice == 3) {
            System.out.print("Enter hours from now for scheduled delivery: ");
            int hoursAhead = readNumber(scanner);
            LocalDateTime scheduledTime = LocalDateTime.now().plusHours(hoursAhead);
            return orderService.placeScheduledOrder(customer, restaurant, address, items, scheduledTime);
        }
        return orderService.placeStandardOrder(customer, restaurant, address, items);
    }

    private static PricingStrategy selectPricingStrategy(Scanner scanner) {
        System.out.print("Select pricing (1 = Normal, 2 = Peak-Hour, 3 = Express, 4 = Promo 10% off): ");
        int choice = readNumber(scanner);
        if (choice == 2) {
            return new PeakHourPricingStrategy(new SystemTimeService(), new BigDecimal("1.20"));
        }
        if (choice == 3) {
            return new ExpressDeliveryPricingStrategy();
        }
        if (choice == 4) {
            return new PromotionalPricingStrategy(new PercentageDiscountStrategy(new BigDecimal("10")));
        }
        return new NormalPricingStrategy();
    }

    private static int readNumber(Scanner scanner) {
        try {
            return Integer.parseInt(scanner.nextLine().trim());
        } catch (NumberFormatException exception) {
            return -1;
        }
    }

    private static double readDecimal(Scanner scanner) {
        try {
            return Double.parseDouble(scanner.nextLine().trim());
        } catch (NumberFormatException exception) {
            return 0.0;
        }
    }
}
