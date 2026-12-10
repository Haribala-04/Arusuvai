package com.arusuvai.service;

import com.arusuvai.config.AppProperties;
import com.arusuvai.dto.ReservationDtos;
import com.arusuvai.entity.DiningTable;
import com.arusuvai.entity.Reservation;
import com.arusuvai.entity.ReservationStatus;
import com.arusuvai.entity.Restaurant;
import com.arusuvai.entity.RestaurantOpeningHour;
import com.arusuvai.exception.BadRequestException;
import com.arusuvai.exception.ResourceNotFoundException;
import com.arusuvai.repository.DiningTableRepository;
import com.arusuvai.repository.OpeningHourRepository;
import com.arusuvai.repository.ReservationRepository;
import com.arusuvai.repository.RestaurantRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Works out which time slots exist for a restaurant on a date and which tables are free in each.
 * The same rules are re-checked inside the booking transaction ({@link ReservationService}).
 */
@Service
public class AvailabilityService {

    private final RestaurantRepository restaurantRepository;
    private final OpeningHourRepository openingHourRepository;
    private final DiningTableRepository tableRepository;
    private final ReservationRepository reservationRepository;
    private final DtoMapper mapper;
    private final AppProperties props;
    private final Clock clock;

    public AvailabilityService(RestaurantRepository restaurantRepository,
                               OpeningHourRepository openingHourRepository,
                               DiningTableRepository tableRepository,
                               ReservationRepository reservationRepository,
                               DtoMapper mapper, AppProperties props, Clock clock) {
        this.restaurantRepository = restaurantRepository;
        this.openingHourRepository = openingHourRepository;
        this.tableRepository = tableRepository;
        this.reservationRepository = reservationRepository;
        this.mapper = mapper;
        this.props = props;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public ReservationDtos.Availability getAvailability(Long restaurantId, LocalDate date, int guests) {
        Restaurant restaurant = restaurantRepository.findByIdAndActiveTrue(restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Restaurant not found"));
        validateDate(date);
        validateGuests(guests);

        int duration = restaurant.getReservationDurationMinutes();
        RestaurantOpeningHour hours = openingHourRepository
                .findByRestaurantIdAndDayOfWeek(restaurantId, date.getDayOfWeek()).orElse(null);
        List<LocalTime> starts = slotStarts(restaurant, hours);
        if (starts.isEmpty()) {
            return new ReservationDtos.Availability(date, guests, false,
                    "The restaurant is closed on this day.", duration, List.of());
        }

        List<DiningTable> suitable = tableRepository
                .findByRestaurantIdAndActiveTrueAndCapacityGreaterThanEqualOrderByCapacityAscLabelAsc(restaurantId, guests);
        List<Reservation> live = reservationRepository.findLive(restaurantId, date, ReservationStatus.BLOCKING);

        LocalDateTime now = LocalDateTime.now(clock);
        List<ReservationDtos.Slot> slots = new ArrayList<>();
        for (LocalTime start : starts) {
            if (date.equals(now.toLocalDate()) && !start.isAfter(now.toLocalTime())) {
                continue; // slot already started
            }
            LocalTime end = start.plusMinutes(duration);
            List<ReservationDtos.TableDto> free = suitable.stream()
                    .filter(table -> live.stream().noneMatch(r ->
                            r.getDiningTable().getId().equals(table.getId())
                                    && r.getStartTime().isBefore(end) && r.getEndTime().isAfter(start)))
                    .map(mapper::toTable)
                    .toList();
            slots.add(new ReservationDtos.Slot(start, end, free.size(), free));
        }

        String message = null;
        if (suitable.isEmpty()) {
            message = "No table at this restaurant can seat " + guests + " guests.";
        } else if (slots.isEmpty()) {
            message = "No more time slots are available today.";
        }
        return new ReservationDtos.Availability(date, guests, true, message, duration, slots);
    }

    /**
     * Start times of all bookable slots on one day: from the opening time, every slot-interval minutes,
     * as long as the whole reservation duration still fits before closing time.
     */
    public List<LocalTime> slotStarts(Restaurant restaurant, RestaurantOpeningHour hours) {
        List<LocalTime> starts = new ArrayList<>();
        if (hours == null || hours.isClosed() || hours.getOpenTime() == null || hours.getCloseTime() == null) {
            return starts;
        }
        int duration = restaurant.getReservationDurationMinutes();
        int interval = Math.max(15, restaurant.getSlotIntervalMinutes());
        LocalTime close = hours.getCloseTime();
        LocalTime t = hours.getOpenTime();
        while (true) {
            LocalTime end = t.plusMinutes(duration);
            if (end.isBefore(t) || end.isAfter(close)) {
                break; // wrapped past midnight, or ends after closing time
            }
            starts.add(t);
            LocalTime next = t.plusMinutes(interval);
            if (!next.isAfter(t)) {
                break; // wrapped past midnight
            }
            t = next;
        }
        return starts;
    }

    public void validateDate(LocalDate date) {
        LocalDate today = LocalDate.now(clock);
        if (date.isBefore(today)) {
            throw new BadRequestException("Reservations cannot be made for past dates");
        }
        if (date.isAfter(today.plusDays(props.getReservation().getMaxAdvanceDays()))) {
            throw new BadRequestException("Reservations can only be made up to "
                    + props.getReservation().getMaxAdvanceDays() + " days in advance");
        }
    }

    public void validateGuests(int guests) {
        int max = props.getReservation().getMaxGuests();
        if (guests < 1 || guests > max) {
            throw new BadRequestException("Number of guests must be between 1 and " + max);
        }
    }
}
