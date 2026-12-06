package org.example;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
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

    private String runAppWithInput(String input) throws IOException {
        InputStream originalIn = System.in;
        PrintStream originalOut = System.out;
        ByteArrayOutputStream capturedOut = new ByteArrayOutputStream();
        try {
            System.setIn(new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8)));
            System.setOut(new PrintStream(capturedOut, true, StandardCharsets.UTF_8));
            App.run(historyFile());
            return capturedOut.toString(StandardCharsets.UTF_8);
        } finally {
            System.setIn(originalIn);
            System.setOut(originalOut);
        }
    }
}
