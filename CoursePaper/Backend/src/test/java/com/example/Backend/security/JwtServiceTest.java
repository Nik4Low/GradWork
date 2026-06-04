package com.example.Backend.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;

class JwtServiceTest {

    private static final String TEST_SECRET =
            "test-jwt-secret-key-with-at-least-sixty-four-characters-for-hs256-signing!!";

    @Test
    void parsesAndValidates() {
        JwtService jwtService = new JwtService(TEST_SECRET, 480);
        UserDetails user = User.builder()
                .username("admin")
                .password("noop")
                .roles("ADMIN")
                .build();

        String token = jwtService.generateToken(user);

        assertEquals("admin", jwtService.extractUsername(token));
        assertTrue(jwtService.isTokenValid(token, user));
    }
}
