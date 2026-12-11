package org.example;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AppTest {
    @TempDir
    Path tempDir;

    private Path historyFile() {
        return tempDir.resolve("orders.csv");
    }

    @Test
    void completesExpressOrderCheckoutAndDeliveryFromConsole() throws IOException {
        String consoleInput = String.join("\n",
                "customer1",
                "demo123",
                "1",
                "1",
                "2",
                "15 Garden Street",
                "DEFAULT",
                "4.0",
                "2",
                "4",
                "n",
                "30.0",
                "1"
        ) + "\n";

        String output = runAppWithInput(consoleInput);

        assertTrue(output.contains("Login successful. Role: CUSTOMER"));
        assertTrue(output.contains("Order placed (EXPRESS). Status: PENDING"));
        assertTrue(output.contains("Payment status: PAID"));
        assertTrue(output.contains("[Notification -> "));
        assertTrue(output.contains("Assigned driver: Ali (BICYCLE)"));
        assertTrue(output.contains("Final order status: DELIVERED"));
        var history = Files.readAllLines(historyFile());
        assertEquals(2, history.size());
        assertTrue(history.get(1).contains(",EXPRESS,DELIVERED,"));
    }

    @Test
    void handlesScheduledOrderCancellationAndInvalidLoginFromConsole() throws IOException {
        String cancelFlowInput = String.join("\n",
                "customer1",
                "demo123",
                "1",
                "1",
                "1",
                "10 Main Street",
                "DEFAULT",
                "6.0",
                "3",
                "2",
                "2",
                "y"
        ) + "\n";

        String cancelOutput = runAppWithInput(cancelFlowInput);
        assertTrue(cancelOutput.contains("Order placed (SCHEDULED). Status: PENDING"));
        assertTrue(cancelOutput.contains("Order status: CANCELLED"));

        String failedLoginInput = "customer1\nwrongpass\n";
        String failedLoginOutput = runAppWithInput(failedLoginInput);
        assertTrue(failedLoginOutput.contains("Login failed:"));
        var history = Files.readAllLines(historyFile());
        assertEquals(2, history.size());
        assertTrue(history.get(1).contains(",SCHEDULED,CANCELLED,"));
    }

    @Test
    void managerCanViewCatalogWithoutEnteringCheckout() throws IOException {
        String output = runAppWithInput("manager1\ndemo456\n");

        assertTrue(output.contains("Login successful. Role: MANAGER"));
        assertTrue(output.contains("Open Kitchen"));
        assertFalse(output.contains("Enter restaurant number"));
    }

    @Test
    void customerCanSkipOrdering() throws IOException {
        String output = runAppWithInput("customer1\ndemo123\n0\n");

        assertTrue(output.contains("Available restaurants:"));
        assertFalse(output.contains("Enter menu item number"));
        assertFalse(Files.exists(historyFile()));
    }

    @ParameterizedTest
    @ValueSource(strings = {"abc", "99"})
    void rejectsInvalidRestaurantChoices(String choice) throws IOException {
        String output = runAppWithInput("customer1\ndemo123\n" + choice + "\n");

        assertTrue(output.contains("Invalid restaurant choice."));
        assertFalse(Files.exists(historyFile()));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "99"})
    void rejectsInvalidMenuChoices(String choice) throws IOException {
        String output = runAppWithInput("customer1\ndemo123\n1\n" + choice + "\n");

        assertTrue(output.contains("Invalid menu item choice."));
        assertFalse(Files.exists(historyFile()));
    }

    @Test
    void deliversStandardOrderUsingFastestDriverOption() throws IOException {
        String input = String.join("\n", "customer1", "demo123", "1", "1", "1",
                "10 Main Street", "DEFAULT", "4.0", "1", "1", "n", "20.00", "2") + "\n";

        String output = runAppWithInput(input);

        assertTrue(output.contains("Order placed (STANDARD). Status: PENDING"));
        assertTrue(output.contains("Final Bill: $12.50"));
        assertTrue(output.contains("Final order status: DELIVERED"));
        assertTrue(Files.readString(historyFile()).contains(",STANDARD,DELIVERED,"));
    }

    @Test
    void rejectsNonNumericCashAndLeavesOrderPending() throws IOException {
        String input = String.join("\n", "customer1", "demo123", "1", "1", "1",
                "10 Main Street", "DEFAULT", "4.0", "1", "1", "n", "abc") + "\n";

        String output = runAppWithInput(input);

        assertTrue(output.contains("Payment amount must be greater than zero"));
        assertTrue(Files.readString(historyFile()).contains(",STANDARD,PENDING,"));
    }

    private String runAppWithInput(String input) throws IOException {
        ByteArrayOutputStream capturedOut = new ByteArrayOutputStream();
        try (ByteArrayInputStream inputStream = new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8));
             PrintWriter output = new PrintWriter(capturedOut, true, StandardCharsets.UTF_8)) {
            App.run(historyFile(), inputStream, output);
            output.flush();
        }
        return capturedOut.toString(StandardCharsets.UTF_8);
    }
}
