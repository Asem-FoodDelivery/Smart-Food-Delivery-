package org.example.service;

import org.example.domain.BicycleDriver;
import org.example.domain.DeliveryDriver;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DriverLifecycleTest {
    @Test
    void driverMustBeBusyBeforeBeingMarkedAvailable() {
        DeliveryDriver driver = new BicycleDriver("BikeAli", 0.5);

        assertThrows(IllegalStateException.class, driver::markAvailable);

        driver.markBusy();
        assertFalse(driver.isAvailable());

        driver.markAvailable();
        assertTrue(driver.isAvailable());
        assertThrows(IllegalStateException.class, driver::markAvailable);
    }
}
