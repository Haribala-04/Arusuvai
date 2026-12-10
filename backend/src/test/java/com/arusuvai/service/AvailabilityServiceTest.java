package com.arusuvai.service;

import com.arusuvai.config.AppProperties;
import com.arusuvai.entity.Restaurant;
import com.arusuvai.entity.RestaurantOpeningHour;
import com.arusuvai.exception.BadRequestException;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Pure unit tests (no Spring, no database) for the slot generation and date/guest rules. */
class AvailabilityServiceTest {

    private static final ZoneId ZONE = ZoneId.of("Asia/Kolkata");
    // fixed "now": 2030-06-10 12:00 IST
    private final Clock clock = Clock.fixed(Instant.parse("2030-06-10T06:30:00Z"), ZONE);
    private final AppProperties props = new AppProperties();
    private final AvailabilityService service = new AvailabilityService(null, null, null, null, null, props, clock);

    private Restaurant restaurant(int duration, int interval) {
        Restaurant r = new Restaurant();
        r.setReservationDurationMinutes(duration);
        r.setSlotIntervalMinutes(interval);
        return r;
    }

    private RestaurantOpeningHour hours(String open, String close, boolean closed) {
        RestaurantOpeningHour h = new RestaurantOpeningHour();
        h.setDayOfWeek(DayOfWeek.MONDAY);
        h.setOpenTime(LocalTime.parse(open));
        h.setCloseTime(LocalTime.parse(close));
        h.setClosed(closed);
        return h;
    }

    @Test
    void slotsStepByIntervalAndLastSlotEndsByClosingTime() {
        List<LocalTime> slots = service.slotStarts(restaurant(90, 60), hours("11:00", "15:00", false));
        // 11:00-12:30, 12:00-13:30, 13:00-14:30 fit; 14:00-15:30 would end after closing
        assertEquals(List.of(LocalTime.of(11, 0), LocalTime.of(12, 0), LocalTime.of(13, 0)), slots);
    }

    @Test
    void slotEndingExactlyAtClosingTimeIsAllowed() {
        List<LocalTime> slots = service.slotStarts(restaurant(60, 60), hours("18:00", "20:00", false));
        assertEquals(List.of(LocalTime.of(18, 0), LocalTime.of(19, 0)), slots);
    }

    @Test
    void configurableDurationAndIntervalChangeTheSlots() {
        List<LocalTime> slots = service.slotStarts(restaurant(120, 30), hours("18:00", "20:30", false));
        assertEquals(List.of(LocalTime.of(18, 0), LocalTime.of(18, 30)), slots);
    }

    @Test
    void closedDayOrMissingHoursHaveNoSlots() {
        assertTrue(service.slotStarts(restaurant(90, 60), hours("11:00", "22:00", true)).isEmpty());
        assertTrue(service.slotStarts(restaurant(90, 60), null).isEmpty());
    }

    @Test
    void lateClosingNearMidnightDoesNotWrapAround() {
        List<LocalTime> slots = service.slotStarts(restaurant(90, 60), hours("21:00", "23:59", false));
        assertEquals(List.of(LocalTime.of(21, 0), LocalTime.of(22, 0)), slots);
    }

    @Test
    void pastDatesAreRejected() {
        BadRequestException ex = assertThrows(BadRequestException.class,
                () -> service.validateDate(LocalDate.of(2030, 6, 9)));
        assertTrue(ex.getMessage().toLowerCase().contains("past"));
    }

    @Test
    void todayAndNearFutureAreAccepted() {
        service.validateDate(LocalDate.of(2030, 6, 10));
        service.validateDate(LocalDate.of(2030, 6, 11));
    }

    @Test
    void datesBeyondTheAdvanceWindowAreRejected() {
        LocalDate tooFar = LocalDate.of(2030, 6, 10).plusDays(props.getReservation().getMaxAdvanceDays() + 1);
        assertThrows(BadRequestException.class, () -> service.validateDate(tooFar));
    }

    @Test
    void guestCountMustBeBetweenOneAndTheMaximum() {
        assertThrows(BadRequestException.class, () -> service.validateGuests(0));
        assertThrows(BadRequestException.class, () -> service.validateGuests(props.getReservation().getMaxGuests() + 1));
        service.validateGuests(1);
        service.validateGuests(props.getReservation().getMaxGuests());
    }
}
