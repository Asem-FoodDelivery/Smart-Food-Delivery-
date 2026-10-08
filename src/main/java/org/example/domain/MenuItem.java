package org.example.domain;

import java.math.BigDecimal;

/**
 * Represents a food item offered by a restaurant.
 */
public class MenuItem {
    /** The display name of the food item. */
    private final String name;

    /** The item's price. */
    private final BigDecimal price;

    /** Whether customers can currently order the item. */
    private final boolean available;

    /**
     * Creates a menu item.
     *
     * @param name the display name
     * @param price the item's price
     * @param available whether the item is currently available
     */
    public MenuItem(String name, BigDecimal price, boolean available) {
        this.name = name;
        this.price = price;
        this.available = available;
    }

    /**
     * Returns the display name.
     *
     * @return the item name
     */
    public String getName() {
        return name;
    }

    /**
     * Returns the item's price.
     *
     * @return the price
     */
    public BigDecimal getPrice() {
        return price;
    }

    /**
     * Checks whether the item can currently be ordered.
     *
     * @return true if the item is available; otherwise false
     */
    public boolean isAvailable() {
        return available;
    }
}
