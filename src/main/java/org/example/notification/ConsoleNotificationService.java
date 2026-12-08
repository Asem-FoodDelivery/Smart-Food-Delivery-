package org.example.notification;

import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.PrintWriter;

public class ConsoleNotificationService implements NotificationService {
    private final PrintWriter output;

    public ConsoleNotificationService() {
        this(new PrintWriter(new FileOutputStream(FileDescriptor.out), true));
    }

    public ConsoleNotificationService(PrintWriter output) {
        this.output = output;
    }

    @Override
    public void sendNotification(String recipient, String message) {
        output.println("[Notification -> " + recipient + "] " + message);
    }
}
