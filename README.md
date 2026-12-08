# Smart Food Delivery Management System

Course project for Software Engineering (10636313), implemented in Java 17 with Maven.

GitHub repository: https://github.com/Asem-15/Smart-Food-Delivery-

## Project Scope

The console application covers five sprints:

1. User authentication and restaurant/menu browsing.
2. Order creation and order operations.
3. Driver assignment, delivery, and notifications.
4. Order lifecycle, pricing strategies, and cash payment.
5. Standard, express, and scheduled orders, plus driver and order polymorphism.

Project source is under `src/main/java`; JUnit tests are under `src/test/java`; the UML class diagram is `docs/class-diagram.puml`.

## Requirements

- JDK 17 or later
- Apache Maven 3.8 or later

Check the installed tools with `java -version` and `mvn -version`.

## Build and Run

From the project root, build the executable JAR:

```bash
mvn clean package
```

Run the console application:

```bash
java -jar target/SmartFoodDelivery-1.0-SNAPSHOT.jar
```

Sample login accounts:

| Role | Username | Password |
| --- | --- | --- |
| Customer | `customer1` | `demo123` |
| Manager | `manager1` | `demo456` |

The app loads users, restaurants, menu items, and drivers from the CSV files under `data/`. Run it from the project root so it can find those files. It creates `data/orders.csv` on the first order and updates the same row by order ID as the status changes.

## Tests and Coverage

Run the JUnit suite and generate the JaCoCo report:

```bash
mvn clean test
```

Open `target/site/jacoco/index.html` in a browser to view instruction, line, and branch coverage.

## Generate Java API Documentation

```bash
javadoc -d target/site/apidocs -sourcepath src/main/java -subpackages org.example
```

The generated documentation is at `target/site/apidocs/index.html`. `MenuItem` is documented completely, including its fields, constructor, and methods.

## Driver Assignment Safety

The application rejects driver assignment to cancelled or delivered orders and orders that already have a driver. Failed assignments leave the candidate driver available. An order cannot transition to `OUT_FOR_DELIVERY` without an assigned driver.

## GitHub Actions

The workflow in `.github/workflows/ci.yml` runs the Maven tests on pushes to `master` and sprint branches, and on pull requests targeting `master`.
