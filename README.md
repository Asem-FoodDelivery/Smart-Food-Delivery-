# Smart Food Delivery Management System

Course project for Software Engineering (10636313).

## Requirements

- Java 17+
- Maven

## Run Tests and Coverage

```bash
mvn clean test
```

The JaCoCo report is generated under `target/site/jacoco/index.html`, and the UML class diagram is located at `docs/class-diagram.puml`.

## Driver assignment safety

Driver assignment is rejected for cancelled or delivered orders and for orders that
already have a driver. A rejected assignment leaves the candidate driver AVAILABLE.
An order cannot transition to `OUT_FOR_DELIVERY` without an assigned driver, even
if the status change is requested directly through `OrderService`.

Regression tests for these invariants are in `DeliveryServiceTest` and
`OrderLifecycleTest`. Run `mvn clean test` before opening a pull request.
