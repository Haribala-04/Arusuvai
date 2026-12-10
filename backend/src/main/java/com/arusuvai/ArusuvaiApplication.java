package com.arusuvai;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Arusuvai - Restaurant Discovery and Table Reservation System.
 * Authentication is done with our own JWT filter, so Spring's default in-memory user is disabled.
 */
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
@EnableScheduling
public class ArusuvaiApplication {

    public static void main(String[] args) {
        SpringApplication.run(ArusuvaiApplication.class, args);
    }
}
