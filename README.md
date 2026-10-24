# Smart Food Delivery Management System

Incremental Java 17 / Maven implementation of the **Smart Food Delivery Management System** across all 5 project sprints using layered architecture, GoF design patterns, JUnit 5, Mockito, and JaCoCo.

## Architecture

1. **Presentation Layer** (`org.example`): Console application (`App`) supporting login, restaurant/menu browsing, order placement across order types, pricing/payment, and delivery tracking.
2. **Application / Service Layer** (`org.example.Service`, `org.example.strategy`, `org.example.notification`):
   - Services: `AuthenticationService`, `RestaurantCatalogService`, `OrderService`, `DeliveryService`, `PricingService`, `PaymentService` / `CashPaymentService`, `TimeService` / `SystemTimeService`.
   - **Strategy Pattern**:
     - Driver Assignment: `DriverSelectionStrategy` (`NearestDriverStrategy`, `FastestDriverStrategy`)
     - Delivery Pricing: `DeliveryCostStrategy` (`DistanceBasedDeliveryCostStrategy`)
     - Dynamic Pricing: `PricingStrategy` (`NormalPricingStrategy`, `PeakHourPricingStrategy`, `ExpressDeliveryPricingStrategy`, `PromotionalPricingStrategy`)
     - Discount Calculation: `DiscountStrategy` (`NoDiscountStrategy`, `PercentageDiscountStrategy`, `FixedAmountDiscountStrategy`)
   - **Observer Pattern**:
     - `OrderObserver` (`CustomerNotificationObserver`, `RestaurantNotificationObserver`, `DriverNotificationObserver`) backed by `NotificationService`.
3. **Domain Layer** (`org.example.domain`):
   - Core entities: `User`, `Restaurant`, `MenuItem`, `DeliveryAddress`, `OrderItem`, `Payment`.
   - Polymorphic Order hierarchy: `Order` (`StandardOrder`, `ExpressOrder`, `ScheduledOrder`).
   - Polymorphic Driver hierarchy: `DeliveryDriver` (`BicycleDriver`, `MotorcycleDriver`, `CarDriver`, `ElectricVehicleDriver`).
4. **Persistence Layer** (`org.example.repository`):
   - `OrderRepository` (`InMemoryOrderRepository`) and `DriverRepository` (`InMemoryDriverRepository`).

## Sprint Breakdown

- **Sprint 1 (`sp1/auth-and-catalog`)**: Customer/Manager authentication, open restaurant catalog filtering, and available menu item display.
- **Sprint 2 (`sp2/order-operations`)**: Order placement, total calculation, validation of items/quantities/zones/minimum order value, and order cancellation rules.
- **Sprint 3 (`sp3/delivery-and-notifications`)**: Driver assignment (`AVAILABLE` / `BUSY`), smart driver selection strategies, and Observer-based customer/restaurant/driver notifications.
- **Sprint 4 (`sp4/delivery-pricing-and-payment`)**: Full order lifecycle (`Pending -> Confirmed -> Preparing -> Ready -> Out for Delivery -> Delivered`), distance-based delivery fees, dynamic pricing & discounts, and Cash payment processing.
- **Sprint 5 (`sp5/order-types-and-polymorphism`)**: Polymorphic order types (`StandardOrder`, `ExpressOrder`, `ScheduledOrder`) and driver types (`BicycleDriver`, `MotorcycleDriver`, `CarDriver`, `ElectricVehicleDriver`) with type-specific eligibility rules.

## Build, Test & Coverage

```bash
mvn clean test
```

- **JaCoCo Coverage Report**: `target/site/jacoco/index.html`
- **UML Class Diagram**: `docs/class-diagram.puml`
