package org.example.repository;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.io.BufferedReader;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.example.domain.Order;
import org.example.domain.ScheduledOrder;
import org.example.notification.OrderObserver;

public final class FileOrderHistory implements OrderObserver {
    private static final String HEADER =
            "order_id,recorded_at,customer,restaurant,type,status,street,zone,distance_km,"
            + "scheduled_at,items,final_bill,payment_status,driver\n";

    private final Path path;
    private final Map<Order, UUID> orderIds = new IdentityHashMap<>();

    public FileOrderHistory(Path path) {
        this.path = path;
    }

    @Override
    public synchronized void onOrderEvent(Order order, String eventType) {
        if (!EVENT_STATUS_CHANGED.equals(eventType)) {
            return;
        }

        String items = order.getItems().stream()
                .map(item -> item.getQuantity() + " x " + item.getMenuItem().getName()
                        + " @ " + item.getMenuItem().getPrice().toPlainString())
                .collect(Collectors.joining("; "));
        String scheduledAt = order instanceof ScheduledOrder scheduled
                ? scheduled.getScheduledDeliveryTime().toString() : "";
        String driver = order.getAssignedDriver() == null ? "" : order.getAssignedDriver().getName();
        UUID id = orderIds.computeIfAbsent(order, ignored -> UUID.randomUUID());
        String row = Arrays.stream(new String[] {
                id.toString(), Instant.now().toString(), order.getCustomer().getUsername(),
                order.getRestaurant().getName(), order.getOrderType(), order.getStatus(),
                order.getDeliveryAddress().getStreet(), order.getDeliveryAddress().getZone(),
                Double.toString(order.getDeliveryDistanceKm()), scheduledAt, items,
                order.getFinalBill().toPlainString(), order.getPaymentStatus(), driver
        }).map(FileOrderHistory::csvField).collect(Collectors.joining(","));

        try {
            upsert(path, id, row);
            if (Order.DELIVERED.equals(order.getStatus()) || Order.CANCELLED.equals(order.getStatus())) {
                orderIds.remove(order);
            }
        } catch (IOException exception) {
            throw new UncheckedIOException("Could not save order history to " + path, exception);
        }
    }

    private static String csvField(String value) {
        if (value.indexOf(',') >= 0 || value.indexOf('"') >= 0
                || value.indexOf('\n') >= 0 || value.indexOf('\r') >= 0) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    private static synchronized void upsert(Path path, UUID id, String row) throws IOException {
        Path target = path.toAbsolutePath().normalize();
        Path lockPath = target.resolveSibling(target.getFileName() + ".lock");
        try (FileChannel channel = FileChannel.open(lockPath, StandardOpenOption.CREATE, StandardOpenOption.WRITE);
             FileLock ignored = channel.lock()) {
            Map<String, String> rows = readLatestRows(target);
            rows.put(id.toString(), row);

            Path temporary = Files.createTempFile(target.getParent(), "orders-", ".tmp");
            try {
                Files.writeString(temporary, HEADER + String.join("\n", rows.values()) + "\n");
                Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } finally {
                Files.deleteIfExists(temporary);
            }
        }
    }

    private static Map<String, String> readLatestRows(Path path) throws IOException {
        Map<String, String> rows = new LinkedHashMap<>();
        if (Files.notExists(path)) {
            return rows;
        }

        try (BufferedReader reader = Files.newBufferedReader(path)) {
            String header = reader.readLine();
            if (header == null) {
                return rows;
            }
            if (!HEADER.stripTrailing().equals(header)) {
                throw new IOException("Unexpected orders CSV header");
            }

            StringBuilder record = new StringBuilder();
            boolean insideQuotes = false;
            String line;
            while ((line = reader.readLine()) != null) {
                if (record.length() > 0) {
                    record.append('\n');
                } else if (line.isBlank()) {
                    continue;
                }
                record.append(line);
                if (line.chars().filter(character -> character == '"').count() % 2 != 0) {
                    insideQuotes = !insideQuotes;
                }
                if (!insideQuotes) {
                    int separator = record.indexOf(",");
                    if (separator <= 0) {
                        throw new IOException("Order row is missing its ID");
                    }
                    rows.put(record.substring(0, separator), record.toString());
                    record.setLength(0);
                }
            }
            if (insideQuotes) {
                throw new IOException("Unterminated quoted field in orders CSV");
            }
        }
        return rows;
    }
}
