package org.example.service;

import java.util.List;
import org.example.domain.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AuthenticationServiceTest {

    private AuthenticationService authenticationService;

    @BeforeEach
    void setUp() {
        List<User> users = List.of(
                new User("customer1", "demo123", User.CUSTOMER),
                new User("manager1", "demo456", User.MANAGER)
        );

        authenticationService = new AuthenticationService(users);
    }

    @Test
    void validCustomerCredentialsReturnCustomer() {
        User loggedInUser = authenticationService.login("customer1", "demo123");

        assertEquals(User.CUSTOMER, loggedInUser.getRole());
    }

    @Test
    void validManagerCredentialsReturnManager() {
        User loggedInUser = authenticationService.login("manager1", "demo456");

        assertEquals(User.MANAGER, loggedInUser.getRole());
    }

    @Test
    void invalidPasswordThrowsException() {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> authenticationService.login("customer1", "wrong")
        );

        assertEquals("Invalid username or password", exception.getMessage());
    }

    @Test
    void unknownUsernameThrowsException() {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> authenticationService.login("unknown", "demo123")
        );

        assertEquals("Invalid username or password", exception.getMessage());
    }
}
