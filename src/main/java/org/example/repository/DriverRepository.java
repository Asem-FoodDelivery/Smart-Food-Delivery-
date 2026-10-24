package org.example.repository;

import java.util.List;
import org.example.domain.DeliveryDriver;

public interface DriverRepository {
    void save(DeliveryDriver driver);

    List<DeliveryDriver> findAll();

    List<DeliveryDriver> findAvailableDrivers();
}
