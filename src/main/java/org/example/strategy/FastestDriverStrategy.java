package org.example.strategy;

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

        DeliveryDriver fastest = null;
        for (DeliveryDriver driver : drivers) {
            if (driver != null && driver.isAvailable() && driver.canDeliver(order)) {
                if (fastest == null || isFaster(driver, fastest)) {
                    fastest = driver;
                }
            }
        }

        return Optional.ofNullable(fastest);
    }

    private boolean isFaster(DeliveryDriver candidate, DeliveryDriver currentBest) {
        double candidateEta = candidate.getEstimatedArrivalTimeHours();
        double bestEta = currentBest.getEstimatedArrivalTimeHours();
        if (Double.compare(candidateEta, bestEta) != 0) {
            return candidateEta < bestEta;
        }
        return candidate.getAverageSpeedKmh() > currentBest.getAverageSpeedKmh();
    }
}
