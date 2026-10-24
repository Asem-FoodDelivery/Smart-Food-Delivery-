package org.example.strategy;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import org.example.domain.DeliveryDriver;
import org.example.domain.Order;

public class FastestDriverStrategy implements DriverSelectionStrategy {

    @Override
    public Optional<DeliveryDriver> selectDriver(List<DeliveryDriver> drivers, Order order) {
        if (drivers == null || order == null) {
            return Optional.empty();
        }
        return drivers.stream()
                .filter(driver -> driver != null && driver.isAvailable() && driver.canDeliver(order))
                .min(Comparator.comparingDouble(DeliveryDriver::getEstimatedArrivalTimeHours)
                        .thenComparing(Comparator.comparingDouble(DeliveryDriver::getAverageSpeedKmh).reversed()));
    }
}
