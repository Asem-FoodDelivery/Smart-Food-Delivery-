package org.example.service;

import java.util.List;
import org.example.domain.CarDriver;
import org.example.repository.InMemoryDriverRepository;
import static org.junit.jupiter.api.Assertions.assertEquals;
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

    @Test
    void busyDriverCannotBeMarkedBusyAgain() {
        DeliveryDriver driver = new CarDriver("CarSara", 2.0);
        driver.markBusy();

        assertThrows(IllegalStateException.class, driver::markBusy);
        assertEquals(DeliveryDriver.BUSY, driver.getStatus());
    }

    @Test
    void availableDriverListFollowsStatusChanges() {
        DeliveryDriver driver = new CarDriver("CarSara", 2.0);
        InMemoryDriverRepository repository = new InMemoryDriverRepository(List.of(driver));

        driver.markBusy();
        assertEquals(List.of(), repository.findAvailableDrivers());

        driver.markAvailable();
        assertEquals(List.of(driver), repository.findAvailableDrivers());
    }
}
