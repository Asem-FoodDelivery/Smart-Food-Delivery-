package org.example;

import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintWriter;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Scanner;
import org.example.service.AuthenticationService;
import org.example.service.DeliveryService;
import org.example.service.OrderService;
import org.example.service.PricingService;
import org.example.service.RestaurantCatalogService;
import org.example.service.SystemTimeService;
import org.example.service.TimeService;
import org.example.domain.DeliveryAddress;
import org.example.domain.DeliveryDriver;
import org.example.domain.ExpressOrder;
import org.example.domain.MenuItem;
import org.example.domain.Order;
import org.example.domain.OrderItem;
import org.example.domain.Payment;
import org.example.domain.Restaurant;
import org.example.domain.User;
import org.example.notification.ConsoleNotificationService;
import org.example.notification.NotificationService;
import org.example.repository.FileDataLoader;
import org.example.repository.FileOrderHistory;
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
    private final PrintWriter output;
    private final TimeService timeService = new SystemTimeService();

    private App(PrintWriter output) {
        this.output = output;
    }

    public static void main(String[] args) throws IOException {
        run(Path.of("data", "orders.csv"));
    }

    static void run(Path orderHistory) throws IOException {
        PrintWriter output = new PrintWriter(new FileOutputStream(FileDescriptor.out), true);
        run(orderHistory, System.in, output);
    }

    static void run(Path orderHistory, InputStream input, PrintWriter output) throws IOException {
        new App(output).run(input, orderHistory);
    }

    private void run(InputStream input, Path orderHistory) throws IOException {
        List<User> users = FileDataLoader.loadUsers();

        List<Restaurant> restaurants = FileDataLoader.loadRestaurants();
        List<DeliveryDriver> drivers = FileDataLoader.loadDrivers();

        AuthenticationService authenticationService = new AuthenticationService(users);
        RestaurantCatalogService catalogService = new RestaurantCatalogService(restaurants);

        try (Scanner scanner = new Scanner(input)) {
            output.println("Smart Food Delivery");
            prompt("Username: ");
            String username = scanner.nextLine();
            prompt("Password: ");
            String password = scanner.nextLine();

            try {
                User loggedInUser = authenticationService.login(username, password);
                output.println("Login successful. Role: " + loggedInUser.getRole());
                displayCatalog(catalogService);
                if (User.CUSTOMER.equals(loggedInUser.getRole())) {
                    placeOrderFromConsole(scanner, loggedInUser, catalogService, drivers, orderHistory);
                }
            } catch (IllegalArgumentException exception) {
                output.println("Login failed: " + exception.getMessage());
            }
        }
    }

    private void displayCatalog(RestaurantCatalogService catalogService) {
        List<Restaurant> openRestaurants = catalogService.getOpenRestaurants();

        output.println("\nAvailable restaurants:");
        for (int index = 0; index < openRestaurants.size(); index++) {
            Restaurant restaurant = openRestaurants.get(index);
            output.println((index + 1) + ". " + restaurant.getName());

            List<MenuItem> availableItems = catalogService.getAvailableMenuItems(restaurant);
            for (MenuItem item : availableItems) {
                output.println("  " + item.getName() + " - $" + item.getPrice());
            }
        }
    }

    private void placeOrderFromConsole(
            Scanner scanner,
            User customer,
            RestaurantCatalogService catalogService,
            List<DeliveryDriver> drivers,
            Path orderHistory
    ) throws IOException {
        List<Restaurant> restaurants = catalogService.getOpenRestaurants();
        prompt("\nEnter restaurant number to order from (0 to skip): ");
        int restaurantChoice = readNumber(scanner);
        if (restaurantChoice == 0) {
            return;
        }
        if (restaurantChoice < 1 || restaurantChoice > restaurants.size()) {
            output.println("Invalid restaurant choice.");
            return;
        }

        Restaurant restaurant = restaurants.get(restaurantChoice - 1);
        List<MenuItem> availableItems = catalogService.getAvailableMenuItems(restaurant);
        output.println("Available items at " + restaurant.getName() + ":");
        for (int index = 0; index < availableItems.size(); index++) {
            MenuItem item = availableItems.get(index);
            output.println((index + 1) + ". " + item.getName() + " - $" + item.getPrice());
        }

        prompt("Enter menu item number: ");
        int itemChoice = readNumber(scanner);
        if (itemChoice < 1 || itemChoice > availableItems.size()) {
            output.println("Invalid menu item choice.");
            return;
        }

        prompt("Enter quantity: ");
        int quantity = readNumber(scanner);
        prompt("Enter delivery street: ");
        String street = scanner.nextLine();
        prompt("Enter delivery zone (" + restaurant.getDeliveryZone() + "): ");
        String zone = scanner.nextLine();
        prompt("Enter delivery distance in km: ");
        double distanceKm = readDecimal(scanner);

        prompt("Select order type (1 = Standard, 2 = Express, 3 = Scheduled): ");
        int orderTypeChoice = readNumber(scanner);

        NotificationService notificationService = new ConsoleNotificationService(output);
        OrderService orderService = new OrderService(notificationService);
        orderService.addObserver(new FileOrderHistory(orderHistory));
        DeliveryAddress address = new DeliveryAddress(street, zone, distanceKm);
        List<OrderItem> items = List.of(new OrderItem(availableItems.get(itemChoice - 1), quantity));

        try {
            Order order = createSelectedOrder(scanner, orderService, customer, restaurant, address, items, orderTypeChoice);
            output.println("Order placed (" + order.getOrderType() + "). Status: " + order.getStatus());

            PricingStrategy pricingStrategy = selectPricingStrategy(scanner);
            if (order instanceof ExpressOrder && pricingStrategy instanceof ExpressDeliveryPricingStrategy) {
                output.println("Express fee is already included in express orders.");
                pricingStrategy = new NormalPricingStrategy();
            }
            PricingService pricingService = new PricingService(pricingStrategy);
            pricingService.calculateFinalBill(order);
            output.println(pricingService.formatBillSummary(order));

            prompt("Cancel this pending order? (y/n): ");
            if (scanner.nextLine().trim().equalsIgnoreCase("y")) {
                orderService.cancelOrder(order);
                output.println("Order status: " + order.getStatus());
                return;
            }

            prompt("Enter cash amount tendered ($" + order.getFinalBill() + " due): ");
            BigDecimal tendered = new BigDecimal(String.valueOf(readDecimal(scanner)));
            Payment payment = orderService.payOrder(order, Payment.CASH, tendered);
            output.println("Payment status: " + payment.getStatus()
                    + " | Change: $" + payment.getChangeAmount());

            orderService.updateOrderStatus(order, Order.CONFIRMED);
            orderService.updateOrderStatus(order, Order.PREPARING);
            orderService.updateOrderStatus(order, Order.READY);

            prompt("Select driver strategy (1 = Nearest, 2 = Fastest): ");
            int strategyChoice = readNumber(scanner);
            DriverSelectionStrategy driverStrategy = (strategyChoice == 2)
                    ? new FastestDriverStrategy()
                    : new NearestDriverStrategy();

            DeliveryService deliveryService = new DeliveryService(drivers, driverStrategy, notificationService);
            DeliveryDriver assignedDriver = deliveryService.assignDriver(order);
            output.println("Assigned driver: " + assignedDriver.getName()
                    + " (" + assignedDriver.getVehicleType() + ")");

            orderService.updateOrderStatus(order, Order.OUT_FOR_DELIVERY);
            orderService.updateOrderStatus(order, Order.DELIVERED);
            output.println("Final order status: " + order.getStatus());
        } catch (UncheckedIOException exception) {
            throw new IOException(exception.getMessage(), exception.getCause());
        } catch (IllegalArgumentException | IllegalStateException exception) {
            output.println("Could not complete order: " + exception.getMessage());
        }
    }

    private Order createSelectedOrder(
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
            prompt("Enter hours from now for scheduled delivery: ");
            int hoursAhead = readNumber(scanner);
            LocalDateTime scheduledTime = timeService.now().plusHours(hoursAhead);
            return orderService.placeScheduledOrder(customer, restaurant, address, items, scheduledTime);
        }
        return orderService.placeStandardOrder(customer, restaurant, address, items);
    }

    private PricingStrategy selectPricingStrategy(Scanner scanner) {
        prompt("Select pricing (1 = Normal, 2 = Peak-Hour, 3 = Express, 4 = Promo 10% off): ");
        int choice = readNumber(scanner);
        if (choice == 2) {
            return new PeakHourPricingStrategy(timeService, new BigDecimal("1.20"));
        }
        if (choice == 3) {
            return new ExpressDeliveryPricingStrategy();
        }
        if (choice == 4) {
            return new PromotionalPricingStrategy(new PercentageDiscountStrategy(new BigDecimal("10")));
        }
        return new NormalPricingStrategy();
    }

    private void prompt(String message) {
        output.print(message);
        output.flush();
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
