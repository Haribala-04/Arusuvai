package com.arusuvai.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Every 5 minutes: finished confirmed bookings become COMPLETED, unanswered past requests are rejected. */
@Component
public class ReservationScheduler {

    private static final Logger log = LoggerFactory.getLogger(ReservationScheduler.class);

    private final ReservationService reservationService;

    public ReservationScheduler(ReservationService reservationService) {
        this.reservationService = reservationService;
    }

    @Scheduled(initialDelay = 60_000, fixedDelay = 300_000)
    public void run() {
        try {
            int[] result = reservationService.housekeeping();
            if (result[0] + result[1] > 0) {
                log.info("Housekeeping: {} reservations completed, {} unanswered requests rejected", result[0], result[1]);
            }
        } catch (Exception e) {
            log.warn("Reservation housekeeping failed: {}", e.getMessage());
        }
    }
}
