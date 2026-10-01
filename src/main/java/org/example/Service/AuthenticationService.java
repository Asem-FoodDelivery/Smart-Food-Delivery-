package org.example.Service;

import java.util.List;
import org.example.domain.User;

public class AuthenticationService {

    private final List<User> users;

    public AuthenticationService(List<User> users) {
        this.users = users;
    }

    public User login(String username, String password) {
        for (User user : users) {
            if (user.getUsername().equals(username)
                    && user.getPassword().equals(password)) {
                return user;
            }
        }

        throw new IllegalArgumentException("Invalid username or password");
    }
}