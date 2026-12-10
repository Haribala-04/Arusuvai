package com.arusuvai.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.List;

/** Typed binding for every "app.*" property in application.properties. */
@Component
@ConfigurationProperties(prefix = "app")
@Getter
@Setter
public class AppProperties {

    private String timezone = "Asia/Kolkata";
    private String uploadDir = "uploads";
    private Jwt jwt = new Jwt();
    private ReservationRules reservation = new ReservationRules();
    private Cors cors = new Cors();
    private Seed seed = new Seed();

    @Getter
    @Setter
    public static class Jwt {
        private String secret = "";
        private long expirationMinutes = 480;
    }

    @Getter
    @Setter
    public static class ReservationRules {
        private int defaultDurationMinutes = 90;
        private int defaultSlotIntervalMinutes = 60;
        private int cancelCutoffHours = 2;
        private int maxGuests = 20;
        private int maxAdvanceDays = 60;
    }

    @Getter
    @Setter
    public static class Cors {
        private List<String> allowedOrigins = List.of("http://localhost:5173");
    }

    @Getter
    @Setter
    public static class Seed {
        private boolean demoData = false;
        private String adminEmail = "";
        private String adminPassword = "";
    }
}
