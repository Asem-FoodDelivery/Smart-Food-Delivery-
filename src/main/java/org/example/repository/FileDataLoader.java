package org.example.repository;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import org.example.domain.BicycleDriver;
import org.example.domain.CarDriver;
import org.example.domain.DeliveryDriver;
import org.example.domain.ElectricVehicleDriver;
import org.example.domain.MenuItem;
import org.example.domain.MotorcycleDriver;
import org.example.domain.Restaurant;
import org.example.domain.User;

public class FileDataLoader {
    private record RestaurantData(String name, boolean open, List<MenuItem> menu) {
    }

    public static List<User> loadUsers() throws IOException {
        return read("users.csv", row -> {
            requireColumns(row, 3);
            return new User(row[0], row[1], row[2]);
        });
    }

    public static List<Restaurant> loadRestaurants() throws IOException {
        Map<String, RestaurantData> byName = new LinkedHashMap<>();
        List<RestaurantData> restaurants = read("restaurants.csv", row -> {
            requireColumns(row, 2);
            RestaurantData restaurant = new RestaurantData(row[0], readBoolean(row[1]), new ArrayList<>());
            if (byName.putIfAbsent(restaurant.name(), restaurant) != null) {
                throw new IllegalArgumentException("Duplicate restaurant: " + restaurant.name());
            }
            return restaurant;
        });

        read("menu.csv", row -> {
            requireColumns(row, 4);
            RestaurantData restaurant = byName.get(row[0]);
            if (restaurant == null) {
                throw new IllegalArgumentException("Unknown restaurant: " + row[0]);
            }
            MenuItem item = new MenuItem(row[1], new BigDecimal(row[2]), readBoolean(row[3]));
            restaurant.menu().add(item);
            return item;
        });

        return restaurants.stream()
                .map(restaurant -> new Restaurant(restaurant.name(), restaurant.open(), restaurant.menu()))
                .toList();
    }

    public static List<DeliveryDriver> loadDrivers() throws IOException {
        return read("drivers.csv", row -> {
            requireColumns(row, "ELECTRIC_VEHICLE".equals(row[0]) ? 4 : 3);
            double distance = Double.parseDouble(row[2]);
            return switch (row[0]) {
                case "BICYCLE" -> new BicycleDriver(row[1], distance);
                case "MOTORCYCLE" -> new MotorcycleDriver(row[1], distance);
                case "CAR" -> new CarDriver(row[1], distance);
                case "ELECTRIC_VEHICLE" -> new ElectricVehicleDriver(row[1], distance, Double.parseDouble(row[3]));
                default -> throw new IllegalArgumentException("Unknown vehicle: " + row[0]);
            };
        });
    }

    private static boolean readBoolean(String value) {
        return switch (value) {
            case "true" -> true;
            case "false" -> false;
            default -> throw new IllegalArgumentException("Expected true or false");
        };
    }

    private static void requireColumns(String[] row, int expected) {
        if (row.length != expected) {
            throw new IllegalArgumentException("Expected " + expected + " columns");
        }
    }

    private static <T> List<T> read(String filename, Function<String[], T> parse) throws IOException {
        Path path = Path.of("data", filename);
        List<String> lines = Files.readAllLines(path);
        List<T> records = new ArrayList<>();
        for (int index = 0; index < lines.size(); index++) {
            String line = lines.get(index);
            if (line.isBlank()) {
                continue;
            }
            try {
                records.add(parse.apply(line.split(",", -1)));
            } catch (IllegalArgumentException exception) {
                throw new IOException(path + " line " + (index + 1) + ": " + exception.getMessage(), exception);
            }
        }
        return records;
    }
}
