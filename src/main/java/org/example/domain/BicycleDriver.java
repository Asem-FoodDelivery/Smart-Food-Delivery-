package org.example.domain;

public class BicycleDriver extends DeliveryDriver {
    public static final double DEFAULT_MAX_DISTANCE_KM = 5.0;
    public static final int DEFAULT_MAX_ITEMS = 5;

    private final double maxDistanceKm;
    private final int maxItems;

    public BicycleDriver(String name, double distanceToRestaurantKm) {
        this(name, distanceToRestaurantKm, 18.0, DEFAULT_MAX_DISTANCE_KM, DEFAULT_MAX_ITEMS);
    }

    public BicycleDriver(
            String name,
            double distanceToRestaurantKm,
            double averageSpeedKmh,
            double maxDistanceKm,
            int maxItems
    ) {
        super(name, distanceToRestaurantKm, averageSpeedKmh);
        if (maxDistanceKm <= 0 || maxItems <= 0) {
            throw new IllegalArgumentException("Bicycle limits must be positive");
        }
        this.maxDistanceKm = maxDistanceKm;
        this.maxItems = maxItems;
    }

    @Override
    public String getVehicleType() {
        return VEHICLE_BICYCLE;
    }

    public double getMaxDistanceKm() {
        return maxDistanceKm;
    }

    public int getMaxItems() {
        return maxItems;
    }

    @Override
    public boolean canDeliver(Order order) {
        if (order == null) {
            return false;
        }
        return order.getDeliveryDistanceKm() <= maxDistanceKm
                && order.getTotalItemCount() <= maxItems;
    }
}
