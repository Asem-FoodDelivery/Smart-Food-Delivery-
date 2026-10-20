package org.example.domain;

import java.math.BigDecimal;
import java.util.List;

public class Restaurant {
    private final String name;
    private final boolean open;
    private final List<MenuItem> menuItems;
    private final String deliveryZone;
    private final BigDecimal minimumOrderValue;

    public Restaurant(String name, boolean open) {
        this(name, open, List.of(), "DEFAULT", BigDecimal.ZERO);
    }

    public Restaurant(String name, boolean open, List<MenuItem> menuItems) {
        this(name, open, menuItems, "DEFAULT", BigDecimal.ZERO);
    }

    public Restaurant(
            String name,
            boolean open,
            List<MenuItem> menuItems,
            String deliveryZone,
            BigDecimal minimumOrderValue
    ) {
        this.name = name;
        this.open = open;
        this.menuItems = List.copyOf(menuItems);
        this.deliveryZone = deliveryZone;
        this.minimumOrderValue = minimumOrderValue;
    }

    public String getName() {
        return name;
    }

    public boolean isOpen() {
        return open;
    }

    public List<MenuItem> getMenuItems() {
        return menuItems;
    }

    public String getDeliveryZone() {
        return deliveryZone;
    }

    public BigDecimal getMinimumOrderValue() {
        return minimumOrderValue;
    }
}
