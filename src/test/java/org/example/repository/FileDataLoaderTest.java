package org.example.repository;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.List;
import org.example.domain.DeliveryDriver;
import org.example.domain.ElectricVehicleDriver;
import org.example.domain.MenuItem;
import org.example.domain.Restaurant;
import org.example.domain.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FileDataLoaderTest {
    @TempDir
    Path data;

    @Test
    void loadsUsersInFileOrderAndSkipsBlankLines() throws IOException {
        Files.writeString(data.resolve("users.csv"), "sam,sample,CUSTOMER\n\nmona,sample,MANAGER\n");

        List<User> users = FileDataLoader.loadUsers(data);

        assertEquals(List.of("sam", "mona"), users.stream().map(User::getUsername).toList());
        assertEquals(User.CUSTOMER, users.get(0).getRole());
        assertEquals("sample", users.get(0).getPassword());
        assertEquals(User.MANAGER, users.get(1).getRole());
    }

    @Test
    void loadsRestaurantsWithTheirMenuAndAvailability() throws IOException {
        Files.writeString(data.resolve("restaurants.csv"), "Cafe,true\nDeli,false\n");
        Files.writeString(data.resolve("menu.csv"), "Cafe,Soup,8.50,true\nCafe,Salad,6.00,false\n");

        List<Restaurant> restaurants = FileDataLoader.loadRestaurants(data);

        assertEquals(List.of("Cafe", "Deli"), restaurants.stream().map(Restaurant::getName).toList());
        assertTrue(restaurants.get(0).isOpen());
        List<MenuItem> menu = restaurants.get(0).getMenuItems();
        assertEquals(List.of("Soup", "Salad"), menu.stream().map(MenuItem::getName).toList());
        assertEquals(new BigDecimal("8.50"), menu.get(0).getPrice());
        assertTrue(menu.get(0).isAvailable());
        assertFalse(menu.get(1).isAvailable());
        assertFalse(restaurants.get(1).isOpen());
        assertTrue(restaurants.get(1).getMenuItems().isEmpty());
    }

    @Test
    void loadsAllVehicleTypesWithTheirDistancesAndBattery() throws IOException {
        Files.writeString(data.resolve("drivers.csv"), """
                BICYCLE,Ali,1.5
                MOTORCYCLE,Lina,2.5
                CAR,Nour,3.5
                ELECTRIC_VEHICLE,Omar,4.5,75
                """);

        List<DeliveryDriver> drivers = FileDataLoader.loadDrivers(data);

        assertEquals(List.of("Ali", "Lina", "Nour", "Omar"), drivers.stream().map(DeliveryDriver::getName).toList());
        assertEquals(List.of("BICYCLE", "MOTORCYCLE", "CAR", "ELECTRIC_VEHICLE"),
                drivers.stream().map(DeliveryDriver::getVehicleType).toList());
        assertEquals(List.of(1.5, 2.5, 3.5, 4.5),
                drivers.stream().map(DeliveryDriver::getDistanceToRestaurantKm).toList());
        assertEquals(75.0, assertInstanceOf(ElectricVehicleDriver.class, drivers.get(3)).getBatteryPercentage());
    }

    @Test
    void rejectsDuplicateRestaurantsAndReportsTheSecondLine() throws IOException {
        Files.writeString(data.resolve("restaurants.csv"), "Cafe,true\nCafe,false\n");

        IOException error = assertThrows(IOException.class, () -> FileDataLoader.loadRestaurants(data));

        assertTrue(error.getMessage().contains("restaurants.csv line 2: Duplicate restaurant: Cafe"));
    }

    @ParameterizedTest
    @CsvSource(value = {
        "Other,Soup,8.50,true|Unknown restaurant: Other",
        "Cafe,Soup,8.50,yes|Expected true or false",
        "Cafe,Soup,8.50|Expected 4 columns"
    }, delimiter = '|')
    void rejectsInvalidMenuRowsWithFileAndLine(String row, String reason) throws IOException {
        Files.writeString(data.resolve("restaurants.csv"), "Cafe,true\n");
        Files.writeString(data.resolve("menu.csv"), "\n" + row + "\n");

        IOException error = assertThrows(IOException.class, () -> FileDataLoader.loadRestaurants(data));

        assertTrue(error.getMessage().contains("menu.csv line 2: " + reason));
    }

    @ParameterizedTest
    @CsvSource(value = {
        "SCOOTER,Ali,1.5|Unknown vehicle: SCOOTER",
        "ELECTRIC_VEHICLE,Omar,2|Expected 4 columns"
    }, delimiter = '|')
    void rejectsUnsupportedOrIncompleteVehicleRows(String row, String reason) throws IOException {
        Files.writeString(data.resolve("drivers.csv"), row + "\n");

        IOException error = assertThrows(IOException.class, () -> FileDataLoader.loadDrivers(data));

        assertTrue(error.getMessage().contains("drivers.csv line 1: " + reason));
    }

    @Test
    void reportsMissingDataFile() {
        assertThrows(NoSuchFileException.class, () -> FileDataLoader.loadUsers(data));
    }
}
