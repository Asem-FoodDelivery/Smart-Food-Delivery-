package org.example.service;

import java.math.BigDecimal;
import java.util.List;
import org.example.domain.MenuItem;
import org.example.domain.Restaurant;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RestaurantCatalogServiceTest {

    @Test
    void returnsOpenRestaurantsAndHidesClosedRestaurants() {
        Restaurant openRestaurant = new Restaurant("Open Kitchen", true);
        Restaurant closedRestaurant = new Restaurant("Closed Cafe", false);
        RestaurantCatalogService catalogService = new RestaurantCatalogService(
                List.of(openRestaurant, closedRestaurant)
        );

        List<Restaurant> result = catalogService.getOpenRestaurants();

        assertEquals(1, result.size());
        assertEquals("Open Kitchen", result.get(0).getName());
        assertTrue(result.get(0).isOpen());
    }

    @Test
    void returnsAvailableMenuItemsWithCorrectPrice() {
        MenuItem availableItem = new MenuItem("Chicken Sandwich", new BigDecimal("8.50"), true);
        MenuItem unavailableItem = new MenuItem("Beef Burger", new BigDecimal("10.00"), false);
        Restaurant restaurant = new Restaurant(
                "Open Kitchen",
                true,
                List.of(availableItem, unavailableItem)
        );
        RestaurantCatalogService catalogService = new RestaurantCatalogService(List.of(restaurant));

        List<MenuItem> result = catalogService.getAvailableMenuItems(restaurant);

        assertEquals(1, result.size());
        assertEquals("Chicken Sandwich", result.get(0).getName());
        assertEquals(new BigDecimal("8.50"), result.get(0).getPrice());
        assertTrue(result.get(0).isAvailable());
    }
}
