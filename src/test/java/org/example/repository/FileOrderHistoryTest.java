package org.example.repository;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.example.domain.DeliveryAddress;
import org.example.domain.MenuItem;
import org.example.domain.Order;
import org.example.domain.OrderItem;
import org.example.domain.Restaurant;
import org.example.domain.ScheduledOrder;
import org.example.domain.StandardOrder;
import org.example.domain.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.example.notification.OrderObserver.EVENT_STATUS_CHANGED;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FileOrderHistoryTest {
    private static final String HEADER =
            "order_id,recorded_at,customer,restaurant,type,status,street,zone,distance_km,"
            + "scheduled_at,items,final_bill,payment_status,driver";
    private static final User CUSTOMER = new User("sam", "sample", User.CUSTOMER);
    private static final Restaurant RESTAURANT = new Restaurant("Cafe", true);
    private static final List<OrderItem> ITEMS =
            List.of(new OrderItem(new MenuItem("Soup", new BigDecimal("8.50"), true), 2));

    @TempDir
    Path directory;

    @Test
    void ignoresEventsWithoutAStatusChange() {
        Path csv = directory.resolve("orders.csv");

        new FileOrderHistory(csv).onOrderEvent(order("Market Street"), "PAYMENT_CHANGED");

        assertFalse(Files.exists(csv));
    }

    @Test
    void updatesTheSameOrderIdAndPreservesOtherOrders() throws IOException {
        Path csv = directory.resolve("orders.csv");
        FileOrderHistory history = new FileOrderHistory(csv);
        Order first = order("First Street");
        Order second = order("Second Street");
        history.onOrderEvent(first, EVENT_STATUS_CHANGED);
        history.onOrderEvent(second, EVENT_STATUS_CHANGED);
        List<String> before = Files.readAllLines(csv);

        first.markCancelled();
        history.onOrderEvent(first, EVENT_STATUS_CHANGED);

        List<String> after = Files.readAllLines(csv);
        assertEquals(3, after.size());
        assertEquals(HEADER, after.get(0));
        assertEquals(id(before.get(1)), id(after.get(1)));
        assertNotEquals(id(after.get(1)), id(after.get(2)));
        assertEquals(before.get(2), after.get(2));
        assertTrue(after.get(1).contains(",STANDARD,CANCELLED,First Street,"));
        assertTrue(after.get(2).contains(",STANDARD,PENDING,Second Street,"));
    }

    @Test
    void preservesAnExistingMultilineRowWhenHistoryIsReopened() throws IOException {
        Path csv = directory.resolve("orders.csv");
        var scheduledTime = LocalDateTime.of(2030, 5, 6, 18, 30);
        Order scheduled = new ScheduledOrder(CUSTOMER, RESTAURANT,
                new DeliveryAddress("10 Main, \"Side Door\"\nSecond floor", "DEFAULT", 4.0), ITEMS, scheduledTime);
        new FileOrderHistory(csv).onOrderEvent(scheduled, EVENT_STATUS_CHANGED);
        String before = Files.readString(csv);

        new FileOrderHistory(csv).onOrderEvent(order("Market Street"), EVENT_STATUS_CHANGED);

        String after = Files.readString(csv);
        assertTrue(after.startsWith(before));
        assertTrue(before.contains(",SCHEDULED,PENDING,\"10 Main, \"\"Side Door\"\"\nSecond floor\",DEFAULT,4.0,"));
        assertTrue(before.contains(",2030-05-06T18:30,2 x Soup @ 8.50,"));
        assertTrue(after.substring(before.length()).contains(",STANDARD,PENDING,Market Street,"));
        assertEquals(1, after.lines().filter(HEADER::equals).count());
    }

    @Test
    void writesAHeaderWhenTheExistingHistoryFileIsEmpty() throws IOException {
        Path csv = Files.createFile(directory.resolve("orders.csv"));

        new FileOrderHistory(csv).onOrderEvent(order("Market Street"), EVENT_STATUS_CHANGED);

        assertEquals(HEADER, Files.readAllLines(csv).get(0));
    }

    @ParameterizedTest
    @ValueSource(strings = {"unexpected header\n", "missing-id-separator\n", "id,\"unfinished\n"})
    void preservesMalformedHistoryWhenAnUpdateFails(String badContent) throws IOException {
        Path csv = directory.resolve("orders.csv");
        String contents = badContent.startsWith("unexpected") ? badContent : HEADER + "\n" + badContent;
        Files.writeString(csv, contents);
        FileOrderHistory history = new FileOrderHistory(csv);

        Order order = order("Market Street");
        UncheckedIOException error = assertThrows(UncheckedIOException.class,
                () -> history.onOrderEvent(order, EVENT_STATUS_CHANGED));

        assertTrue(error.getMessage().contains("Could not save order history"));
        assertEquals(contents, Files.readString(csv));
    }

    private static Order order(String street) {
        return new StandardOrder(CUSTOMER, RESTAURANT, new DeliveryAddress(street, "DEFAULT", 3.0), ITEMS);
    }

    private static UUID id(String row) {
        return UUID.fromString(row.substring(0, row.indexOf(',')));
    }
}
