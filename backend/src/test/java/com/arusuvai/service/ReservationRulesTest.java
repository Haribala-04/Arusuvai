package com.arusuvai.service;

import com.arusuvai.entity.ReservationStatus;
import com.arusuvai.exception.BadRequestException;
import org.junit.jupiter.api.Test;

import static com.arusuvai.entity.ReservationStatus.CANCELLED;
import static com.arusuvai.entity.ReservationStatus.COMPLETED;
import static com.arusuvai.entity.ReservationStatus.CONFIRMED;
import static com.arusuvai.entity.ReservationStatus.PENDING;
import static com.arusuvai.entity.ReservationStatus.REJECTED;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReservationRulesTest {

    @Test
    void ownerCanConfirmOrRejectPendingRequests() {
        assertTrue(ReservationService.isAllowedTransition(PENDING, CONFIRMED));
        assertTrue(ReservationService.isAllowedTransition(PENDING, REJECTED));
        assertFalse(ReservationService.isAllowedTransition(PENDING, COMPLETED));
        assertFalse(ReservationService.isAllowedTransition(PENDING, CANCELLED));
    }

    @Test
    void ownerCanCompleteOrCancelConfirmedBookings() {
        assertTrue(ReservationService.isAllowedTransition(CONFIRMED, COMPLETED));
        assertTrue(ReservationService.isAllowedTransition(CONFIRMED, CANCELLED));
        assertFalse(ReservationService.isAllowedTransition(CONFIRMED, PENDING));
        assertFalse(ReservationService.isAllowedTransition(CONFIRMED, REJECTED));
    }

    @Test
    void finishedStatusesAreTerminal() {
        for (ReservationStatus terminal : new ReservationStatus[]{REJECTED, CANCELLED, COMPLETED}) {
            for (ReservationStatus target : ReservationStatus.values()) {
                assertFalse(ReservationService.isAllowedTransition(terminal, target),
                        terminal + " -> " + target + " must not be allowed");
            }
        }
    }

    @Test
    void invalidTransitionThrowsBadRequest() {
        assertThrows(BadRequestException.class, () -> ReservationService.requireAllowedTransition(REJECTED, CONFIRMED));
    }

    @Test
    void onlyPendingAndConfirmedHoldATable() {
        assertEquals(java.util.List.of(PENDING, CONFIRMED), ReservationStatus.BLOCKING);
        assertTrue(PENDING.isBlocking());
        assertTrue(CONFIRMED.isBlocking());
        assertFalse(CANCELLED.isBlocking());
        assertFalse(REJECTED.isBlocking());
        assertFalse(COMPLETED.isBlocking());
    }
}
