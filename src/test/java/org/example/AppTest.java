package org.example;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit and console integration tests for {@link App}.
 */
public class AppTest {

    @Test
    public void completesFullExpressOrderCheckoutAndDeliveryFlowFromConsole() {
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
    }

    @Test
    public void handlesScheduledOrderCancellationAndInvalidLoginFromConsole() {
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
    }

    private String runAppWithInput(String input) {
        InputStream originalIn = System.in;
        PrintStream originalOut = System.out;
        ByteArrayOutputStream capturedOut = new ByteArrayOutputStream();
        try {
            System.setIn(new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8)));
            System.setOut(new PrintStream(capturedOut, true, StandardCharsets.UTF_8));
            App.main(new String[0]);
            return capturedOut.toString(StandardCharsets.UTF_8);
        } finally {
            System.setIn(originalIn);
            System.setOut(originalOut);
        }
    }
}
