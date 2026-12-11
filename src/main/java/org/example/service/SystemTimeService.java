package org.example.service;

import java.time.LocalDateTime;
import java.time.ZoneId;

public class SystemTimeService implements TimeService {

    @Override
    public LocalDateTime now() {
        return LocalDateTime.now(ZoneId.systemDefault());
    }
}
