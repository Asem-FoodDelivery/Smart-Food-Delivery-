package org.example.repository;

import java.util.ArrayList;
import java.util.List;
import org.example.domain.DeliveryDriver;

public class InMemoryDriverRepository implements DriverRepository {
    private final List<DeliveryDriver> drivers = new ArrayList<>();

    public InMemoryDriverRepository() {
    }

    public InMemoryDriverRepository(List<DeliveryDriver> initialDrivers) {
        if (initialDrivers != null) {
            for (DeliveryDriver driver : initialDrivers) {
                save(driver);
            }
        }
    }

    @Override
    public void save(DeliveryDriver driver) {
        if (driver == null) {
            throw new IllegalArgumentException("Driver is required");
        }
        if (!drivers.contains(driver)) {
            drivers.add(driver);
        }
    }

    @Override
    public List<DeliveryDriver> findAll() {
        return List.copyOf(drivers);
    }

    @Override
    public List<DeliveryDriver> findAvailableDrivers() {
        List<DeliveryDriver> availableDrivers = new ArrayList<>();

        for (DeliveryDriver driver : drivers) {
            if (driver.isAvailable()) {
                availableDrivers.add(driver);
            }
        }

        return availableDrivers;
    }
}
