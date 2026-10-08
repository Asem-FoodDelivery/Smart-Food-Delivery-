package org.example.domain;

import java.util.List;

public class Restaurant {
    private final String name;
    private final boolean open;
    private final List<MenuItem> menuItems;

    public Restaurant(String name, boolean open) {
        this(name, open, List.of());
    }

    public Restaurant(String name, boolean open, List<MenuItem> menuItems) {
        this.name = name;
        this.open = open;
        this.menuItems = List.copyOf(menuItems);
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
}
