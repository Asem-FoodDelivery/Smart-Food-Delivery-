package org.example;

import java.math.BigDecimal;
import java.util.List;
import java.util.Scanner;
import org.example.Service.AuthenticationService;
import org.example.Service.RestaurantCatalogService;
import org.example.domain.MenuItem;
import org.example.domain.Restaurant;
import org.example.domain.User;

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
            } catch (IllegalArgumentException exception) {
                System.out.println("Login failed: " + exception.getMessage());
            }
        }
    }

    private static void displayCatalog(RestaurantCatalogService catalogService) {
        List<Restaurant> openRestaurants = catalogService.getOpenRestaurants();

        System.out.println("\nAvailable restaurants:");
        for (Restaurant restaurant : openRestaurants) {
            System.out.println("- " + restaurant.getName());

            List<MenuItem> availableItems = catalogService.getAvailableMenuItems(restaurant);
            for (MenuItem item : availableItems) {
                System.out.println("  " + item.getName() + " - $" + item.getPrice());
            }
        }
    }
}
