package org.example.domain;

/**
 * Represents a delivery driver who can be assigned to fulfill food orders.
 */
public class DeliveryDriver {
    /** Status value indicating that the driver can accept a new order. */
    public static final String AVAILABLE = "AVAILABLE";

    /** Status value indicating that the driver is currently handling an order. */
    public static final String BUSY = "BUSY";

    /** Vehicle type constant for a generic driver. */
    public static final String VEHICLE_GENERIC = "GENERIC";

    /** Vehicle type constant for a bicycle driver. */
    public static final String VEHICLE_BICYCLE = "BICYCLE";

    /** Vehicle type constant for a motorcycle driver. */
    public static final String VEHICLE_MOTORCYCLE = "MOTORCYCLE";

    /** Vehicle type constant for a car driver. */
    public static final String VEHICLE_CAR = "CAR";

    /** Vehicle type constant for an electric vehicle driver. */
    public static final String VEHICLE_ELECTRIC = "ELECTRIC_VEHICLE";

    /** The driver's full or display name. */
    private final String name;

    /** Distance in kilometers from the driver's current position to the restaurant. */
    private final double distanceToRestaurantKm;

    /** Average travel speed of the driver in kilometers per hour. */
    private final double averageSpeedKmh;

    /** Current availability status of the driver. */
    private String status;

    /**
     * Creates an available delivery driver.
     *
     * @param name the driver's name
     * @param distanceToRestaurantKm distance to the restaurant in kilometers
     * @param averageSpeedKmh average travel speed in kilometers per hour
     */
    public DeliveryDriver(String name, double distanceToRestaurantKm, double averageSpeedKmh) {
        this(name, AVAILABLE, distanceToRestaurantKm, averageSpeedKmh);
    }

    /**
     * Creates a delivery driver with an explicit initial status.
     *
     * @param name the driver's name
     * @param status initial driver status ({@link #AVAILABLE} or {@link #BUSY})
     * @param distanceToRestaurantKm distance to the restaurant in kilometers
     * @param averageSpeedKmh average travel speed in kilometers per hour
     */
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

    /**
     * Returns the vehicle type operated by this driver.
     *
     * @return the vehicle type identifier
     */
    public String getVehicleType() {
        return VEHICLE_GENERIC;
    }

    /**
     * Returns the driver's name.
     *
     * @return the driver name
     */
    public String getName() {
        return name;
    }

    /**
     * Returns the current status of the driver.
     *
     * @return {@link #AVAILABLE} or {@link #BUSY}
     */
    public String getStatus() {
        return status;
    }

    /**
     * Checks whether the driver is currently available for assignment.
     *
     * @return true if status is {@link #AVAILABLE}; otherwise false
     */
    public boolean isAvailable() {
        return AVAILABLE.equals(status);
    }

    /**
     * Returns the driver's distance to the restaurant in kilometers.
     *
     * @return distance in kilometers
     */
    public double getDistanceToRestaurantKm() {
        return distanceToRestaurantKm;
    }

    /**
     * Returns the driver's average travel speed in kilometers per hour.
     *
     * @return speed in km/h
     */
    public double getAverageSpeedKmh() {
        return averageSpeedKmh;
    }

    /**
     * Calculates the estimated arrival time to the restaurant in hours.
     *
     * @return estimated arrival time in hours
     */
    public double getEstimatedArrivalTimeHours() {
        return distanceToRestaurantKm / averageSpeedKmh;
    }

    /**
     * Marks the driver as busy when assigned to an order.
     */
    public void markBusy() {
        if (!isAvailable()) {
            throw new IllegalStateException("Driver is already busy");
        }
        this.status = BUSY;
    }

    /**
     * Marks the driver as available after completing a delivery.
     */
    public void markAvailable() {
        this.status = AVAILABLE;
    }

    /**
     * Determines whether this driver is eligible to deliver the specified order.
     *
     * @param order the order to evaluate
     * @return true if the driver can fulfill the order; otherwise false
     */
    public boolean canDeliver(Order order) {
        return order != null;
    }
}
