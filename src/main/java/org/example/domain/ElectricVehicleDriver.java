package org.example.domain;

public class ElectricVehicleDriver extends DeliveryDriver {
    public static final double MIN_BATTERY_PERCENTAGE = 15.0;
    public static final double DEFAULT_FULL_RANGE_KM = 40.0;
    public static final int DEFAULT_MAX_ITEMS = 25;

    private final double batteryPercentage;
    private final double availableRangeKm;
    private final int maxItems;

    public ElectricVehicleDriver(
            String name,
            double distanceToRestaurantKm,
            double batteryPercentage
    ) {
        this(
                name,
                distanceToRestaurantKm,
                45.0,
                batteryPercentage,
                (batteryPercentage / 100.0) * DEFAULT_FULL_RANGE_KM,
                DEFAULT_MAX_ITEMS
        );
    }

    public ElectricVehicleDriver(
            String name,
            double distanceToRestaurantKm,
            double averageSpeedKmh,
            double batteryPercentage,
            double availableRangeKm
    ) {
        this(name, distanceToRestaurantKm, averageSpeedKmh, batteryPercentage, availableRangeKm, DEFAULT_MAX_ITEMS);
    }

    public ElectricVehicleDriver(
            String name,
            double distanceToRestaurantKm,
            double averageSpeedKmh,
            double batteryPercentage,
            double availableRangeKm,
            int maxItems
    ) {
        super(name, distanceToRestaurantKm, averageSpeedKmh);
        if (batteryPercentage < 0.0 || batteryPercentage > 100.0) {
            throw new IllegalArgumentException("Battery percentage must be between 0 and 100");
        }
        if (availableRangeKm < 0.0 || maxItems <= 0) {
            throw new IllegalArgumentException("Available range cannot be negative and max items must be positive");
        }
        this.batteryPercentage = batteryPercentage;
        this.availableRangeKm = availableRangeKm;
        this.maxItems = maxItems;
    }

    @Override
    public String getVehicleType() {
        return VEHICLE_ELECTRIC;
    }

    public double getBatteryPercentage() {
        return batteryPercentage;
    }

    public double getAvailableRangeKm() {
        return availableRangeKm;
    }

    @Override
    public boolean canDeliver(Order order) {
        if (order == null) {
            return false;
        }
        return batteryPercentage >= MIN_BATTERY_PERCENTAGE
                && availableRangeKm >= order.getDeliveryDistanceKm()
                && order.getTotalItemCount() <= maxItems;
    }
}
