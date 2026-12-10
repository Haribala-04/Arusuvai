package com.arusuvai.config;

import jakarta.annotation.PostConstruct;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Clock;
import java.time.ZoneId;
import java.util.TimeZone;

@Configuration
public class AppConfig {

    private final AppProperties props;

    public AppConfig(AppProperties props) {
        this.props = props;
    }

    /** Keep LocalDateTime.now() (used by JPA lifecycle callbacks) in the same zone as the Clock bean. */
    @PostConstruct
    void applyTimezone() {
        TimeZone.setDefault(TimeZone.getTimeZone(ZoneId.of(props.getTimezone())));
    }

    /** All "now" calculations go through this clock so they are timezone-aware and testable. */
    @Bean
    public Clock clock() {
        return Clock.system(ZoneId.of(props.getTimezone()));
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
