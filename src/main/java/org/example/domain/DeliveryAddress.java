package org.example.domain;

public class DeliveryAddress {
    private final String street;
    private final String zone;

    public DeliveryAddress(String street, String zone) {
        this.street = street;
        this.zone = zone;
    }

    public String getStreet() {
        return street;
    }

    public String getZone() {
        return zone;
    }
}
