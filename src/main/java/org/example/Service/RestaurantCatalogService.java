package org.example.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import org.example.domain.MenuItem;
import org.example.domain.Restaurant;

public class RestaurantCatalogService {
    private final List<Restaurant> restaurants;

    public RestaurantCatalogService(List<Restaurant> restaurants) {
        this.restaurants = restaurants;
    }

    public List<Restaurant> getOpenRestaurants() {
        List<Restaurant> openRestaurants = new ArrayList<>();

        for (Restaurant restaurant : restaurants) {
            if (restaurant.isOpen()) {
                openRestaurants.add(restaurant);
            }
        }

        return openRestaurants;
    }

    public List<MenuItem> getAvailableMenuItems(Restaurant restaurant) {
        return restaurant.getMenuItems().stream()
                .filter(MenuItem::isAvailable)
                .collect(Collectors.toList());
    }
}
