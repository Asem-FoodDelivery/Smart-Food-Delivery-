package org.example.strategy;

import java.util.List;
import java.util.Optional;
import org.example.domain.DeliveryDriver;
import org.example.domain.Order;

public class NearestDriverStrategy implements DriverSelectionStrategy {

    @Override
    public Optional<DeliveryDriver> selectDriver(List<DeliveryDriver> drivers, Order order) {
        if (drivers == null || order == null) {
            return Optional.empty();
        }

        DeliveryDriver nearest = null;
        for (DeliveryDriver driver : drivers) {
            if (driver != null && driver.isAvailable() && driver.canDeliver(order)) {
                if (nearest == null
                        || driver.getDistanceToRestaurantKm() < nearest.getDistanceToRestaurantKm()) {
                    nearest = driver;
                }
            }
        }

        return Optional.ofNullable(nearest);
    }
}
