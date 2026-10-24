package org.example.domain;

import java.util.List;

public class StandardOrder extends Order {

    public StandardOrder(
            User customer,
            Restaurant restaurant,
            DeliveryAddress deliveryAddress,
            List<OrderItem> items
    ) {
        super(customer, restaurant, deliveryAddress, items);
    }

    @Override
    public String getOrderType() {
        return TYPE_STANDARD;
    }
}
