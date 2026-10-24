package org.example.domain;

public class CarDriver extends DeliveryDriver {
    public static final double DEFAULT_MAX_DISTANCE_KM = 50.0;
    public static final int DEFAULT_MAX_ITEMS = 50;

    private final double maxDistanceKm;
    private final int maxItems;

    public CarDriver(String name, double distanceToRestaurantKm) {
        this(name, distanceToRestaurantKm, 50.0, DEFAULT_MAX_DISTANCE_KM, DEFAULT_MAX_ITEMS);
    }

    public CarDriver(
            String name,
            double distanceToRestaurantKm,
            double averageSpeedKmh,
            double maxDistanceKm,
            int maxItems
    ) {
        super(name, distanceToRestaurantKm, averageSpeedKmh);
        if (maxDistanceKm <= 0 || maxItems <= 0) {
            throw new IllegalArgumentException("Car limits must be positive");
        }
        this.maxDistanceKm = maxDistanceKm;
        this.maxItems = maxItems;
    }

    @Override
    public String getVehicleType() {
        return VEHICLE_CAR;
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
