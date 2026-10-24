package org.example.domain;

public class DeliveryAddress {
    private final String street;
    private final String zone;
    private final double distanceKm;

    public DeliveryAddress(String street, String zone) {
        this(street, zone, 0.0);
    }

    public DeliveryAddress(String street, String zone, double distanceKm) {
        if (distanceKm < 0) {
            throw new IllegalArgumentException("Delivery distance cannot be negative");
        }
        this.street = street;
        this.zone = zone;
        this.distanceKm = distanceKm;
    }

    public String getStreet() {
        return street;
    }

    public String getZone() {
        return zone;
    }

    public double getDistanceKm() {
        return distanceKm;
    }
}
