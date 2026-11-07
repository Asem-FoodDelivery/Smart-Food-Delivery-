package org.example.domain;

public class DeliveryDriver {
    public static final String AVAILABLE = "AVAILABLE";
    public static final String BUSY = "BUSY";

    public static final String VEHICLE_GENERIC = "GENERIC";
    public static final String VEHICLE_BICYCLE = "BICYCLE";
    public static final String VEHICLE_MOTORCYCLE = "MOTORCYCLE";
    public static final String VEHICLE_CAR = "CAR";
    public static final String VEHICLE_ELECTRIC = "ELECTRIC_VEHICLE";

    private final String name;
    private final double distanceToRestaurantKm;
    private final double averageSpeedKmh;
    private String status;

    public DeliveryDriver(String name, double distanceToRestaurantKm, double averageSpeedKmh) {
        this(name, AVAILABLE, distanceToRestaurantKm, averageSpeedKmh);
    }

    public DeliveryDriver(
            String name,
            String status,
            double distanceToRestaurantKm,
            double averageSpeedKmh
    ) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Driver name is required");
        }
        if (!AVAILABLE.equals(status) && !BUSY.equals(status)) {
            throw new IllegalArgumentException("Invalid driver status");
        }
        if (distanceToRestaurantKm < 0) {
            throw new IllegalArgumentException("Distance cannot be negative");
        }
        if (averageSpeedKmh <= 0) {
            throw new IllegalArgumentException("Average speed must be greater than zero");
        }
        this.name = name;
        this.status = status;
        this.distanceToRestaurantKm = distanceToRestaurantKm;
        this.averageSpeedKmh = averageSpeedKmh;
    }

    public String getVehicleType() {
        return VEHICLE_GENERIC;
    }

    public String getName() {
        return name;
    }

    public String getStatus() {
        return status;
    }

    public boolean isAvailable() {
        return AVAILABLE.equals(status);
    }

    public double getDistanceToRestaurantKm() {
        return distanceToRestaurantKm;
    }

    public double getAverageSpeedKmh() {
        return averageSpeedKmh;
    }

    public double getEstimatedArrivalTimeHours() {
        return distanceToRestaurantKm / averageSpeedKmh;
    }

    public void markBusy() {
        if (!isAvailable()) {
            throw new IllegalStateException("Driver is already busy");
        }
        this.status = BUSY;
    }

    public void markAvailable() {
        if (!BUSY.equals(status)) {
            throw new IllegalStateException("Driver is not currently busy");
        }
        this.status = AVAILABLE;
    }

    public boolean canDeliver(Order order) {
        return order != null;
    }
}
