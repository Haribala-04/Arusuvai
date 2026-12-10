package com.arusuvai.service;

import com.arusuvai.config.AppProperties;
import com.arusuvai.dto.ReservationDtos;
import com.arusuvai.entity.DiningTable;
import com.arusuvai.entity.Reservation;
import com.arusuvai.entity.ReservationStatus;
import com.arusuvai.entity.Restaurant;
import com.arusuvai.entity.RestaurantOpeningHour;
import com.arusuvai.entity.User;
import com.arusuvai.exception.BadRequestException;
import com.arusuvai.exception.ConflictException;
import com.arusuvai.exception.ForbiddenException;
import com.arusuvai.exception.ResourceNotFoundException;
import com.arusuvai.repository.DiningTableRepository;
import com.arusuvai.repository.OpeningHourRepository;
import com.arusuvai.repository.ReservationRepository;
import com.arusuvai.repository.RestaurantRepository;
import com.arusuvai.repository.UserRepository;
import com.arusuvai.security.AuthUser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

/**
 * Customer-facing reservation logic. Every rule is enforced here on the server:
 * valid date/time slot, capacity, no overlap on the table, no overlap for the customer.
 */
@Service
public class ReservationService {

    private static final Logger log = LoggerFactory.getLogger(ReservationService.class);

    private final ReservationRepository reservationRepository;
    private final RestaurantRepository restaurantRepository;
    private final DiningTableRepository tableRepository;
    private final OpeningHourRepository openingHourRepository;
    private final UserRepository userRepository;
    private final AvailabilityService availabilityService;
    private final DtoMapper mapper;
    private final AppProperties props;
    private final Clock clock;

    public ReservationService(ReservationRepository reservationRepository,
                              RestaurantRepository restaurantRepository,
                              DiningTableRepository tableRepository,
                              OpeningHourRepository openingHourRepository,
                              UserRepository userRepository,
                              AvailabilityService availabilityService,
                              DtoMapper mapper, AppProperties props, Clock clock) {
        this.reservationRepository = reservationRepository;
        this.restaurantRepository = restaurantRepository;
        this.tableRepository = tableRepository;
        this.openingHourRepository = openingHourRepository;
        this.userRepository = userRepository;
        this.availabilityService = availabilityService;
        this.mapper = mapper;
        this.props = props;
        this.clock = clock;
    }

    /**
     * Books a table. Concurrency strategy:
     * <ol>
     *   <li>The table row is locked FIRST (SELECT ... FOR UPDATE), so concurrent bookings of the same
     *       table are processed one after another.</li>
     *   <li>The overlap check is itself a locking read, so it always sees the latest committed bookings.</li>
     *   <li>A unique index in the database (see schema.sql / DatabaseSafeguards) is the last line of defence.</li>
     * </ol>
     */
    @Transactional
    public ReservationDtos.ReservationDto create(AuthUser auth, ReservationDtos.CreateRequest req) {
        // 1. lock the table before reading anything else
        DiningTable table = tableRepository.findByIdForUpdate(req.tableId())
                .orElseThrow(() -> new ResourceNotFoundException("Table not found"));
        // serialise bookings of the same customer so they cannot double-book themselves either
        User customer = userRepository.findByIdForUpdate(auth.id())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Restaurant restaurant = restaurantRepository.findByIdAndActiveTrue(req.restaurantId())
                .orElseThrow(() -> new ResourceNotFoundException("Restaurant not found"));

        // 2. validate the request against the rules
        availabilityService.validateDate(req.date());
        availabilityService.validateGuests(req.guests());

        if (!table.getRestaurant().getId().equals(restaurant.getId())) {
            throw new BadRequestException("This table does not belong to the selected restaurant");
        }
        if (!table.isActive()) {
            throw new BadRequestException("This table is not available for booking");
        }
        if (req.guests() > table.getCapacity()) {
            throw new BadRequestException("This table seats at most " + table.getCapacity() + " guests");
        }

        RestaurantOpeningHour hours = openingHourRepository
                .findByRestaurantIdAndDayOfWeek(restaurant.getId(), req.date().getDayOfWeek()).orElse(null);
        List<LocalTime> validStarts = availabilityService.slotStarts(restaurant, hours);
        LocalTime start = req.time().withSecond(0).withNano(0);
        if (!validStarts.contains(start)) {
            throw new BadRequestException("The selected time is not a valid reservation slot for this day");
        }

        LocalDateTime now = LocalDateTime.now(clock);
        if (!LocalDateTime.of(req.date(), start).isAfter(now)) {
            throw new BadRequestException("The selected time has already passed");
        }

        LocalTime end = start.plusMinutes(restaurant.getReservationDurationMinutes());

        // 3. conflict checks
        if (!reservationRepository.findOverlappingForUpdate(
                table.getId(), req.date(), start, end, ReservationStatus.BLOCKING).isEmpty()) {
            throw new ConflictException("This table is already booked for the selected time. Please choose another table or slot.");
        }
        if (reservationRepository.countCustomerOverlapping(
                customer.getId(), req.date(), start, end, ReservationStatus.BLOCKING) > 0) {
            throw new ConflictException("You already have a reservation that overlaps with this time.");
        }

        // 4. save
        Reservation reservation = new Reservation();
        reservation.setCustomer(customer);
        reservation.setRestaurant(restaurant);
        reservation.setDiningTable(table);
        reservation.setReservationDate(req.date());
        reservation.setStartTime(start);
        reservation.setEndTime(end);
        reservation.setGuests(req.guests());
        reservation.setStatus(ReservationStatus.PENDING);
        String request = req.specialRequest() == null ? null : req.specialRequest().trim();
        reservation.setSpecialRequest(request == null || request.isEmpty() ? null : request);

        try {
            reservation = reservationRepository.saveAndFlush(reservation);
        } catch (DataIntegrityViolationException ex) {
            log.warn("Database rejected a conflicting reservation for table {}: {}", table.getId(),
                    ex.getMostSpecificCause().getMessage());
            throw new ConflictException("This table was just booked by someone else. Please choose another table or slot.");
        }
        return mapper.toReservation(reservation);
    }

    @Transactional(readOnly = true)
    public List<ReservationDtos.ReservationDto> myReservations(AuthUser auth) {
        return reservationRepository.findByCustomer(auth.id()).stream().map(mapper::toReservation).toList();
    }

    /** A reservation can be read by its customer, by the owner of the restaurant, or by an admin. */
    @Transactional(readOnly = true)
    public ReservationDtos.ReservationDto getById(AuthUser auth, Long id) {
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Reservation not found"));
        boolean allowed = auth.isAdmin()
                || (auth.isCustomer() && reservation.getCustomer().getId().equals(auth.id()))
                || (auth.isOwner() && reservation.getRestaurant().getOwner().getId().equals(auth.id()));
        if (!allowed) {
            // do not reveal that the reservation exists
            throw new ResourceNotFoundException("Reservation not found");
        }
        return mapper.toReservation(reservation);
    }

    @Transactional
    public ReservationDtos.ReservationDto cancel(AuthUser auth, Long id) {
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Reservation not found"));
        if (!reservation.getCustomer().getId().equals(auth.id())) {
            throw new ResourceNotFoundException("Reservation not found");
        }
        if (!reservation.getStatus().isBlocking()) {
            throw new BadRequestException("Only pending or confirmed reservations can be cancelled");
        }
        if (!mapper.canCancel(reservation)) {
            throw new BadRequestException("Reservations can only be cancelled at least "
                    + props.getReservation().getCancelCutoffHours() + " hours before they start");
        }
        reservation.setStatus(ReservationStatus.CANCELLED); // releases the table
        return mapper.toReservation(reservationRepository.save(reservation));
    }

    /** Used by the scheduler: completes finished bookings and releases unanswered requests. */
    @Transactional
    public int[] housekeeping() {
        LocalDateTime now = LocalDateTime.now(clock);
        LocalDate date = now.toLocalDate();
        LocalTime time = now.toLocalTime();
        int completed = reservationRepository.completeFinished(date, time, now);
        int expired = reservationRepository.expireUnanswered(date, time, now);
        return new int[]{completed, expired};
    }

    /** Statuses an owner may move a reservation to, from each current status. */
    public static boolean isAllowedTransition(ReservationStatus from, ReservationStatus to) {
        return switch (from) {
            case PENDING -> to == ReservationStatus.CONFIRMED || to == ReservationStatus.REJECTED;
            case CONFIRMED -> to == ReservationStatus.COMPLETED || to == ReservationStatus.CANCELLED;
            default -> false;
        };
    }

    public static void requireAllowedTransition(ReservationStatus from, ReservationStatus to) {
        if (!isAllowedTransition(from, to)) {
            throw new BadRequestException("A " + from + " reservation cannot be changed to " + to);
        }
    }

    /** Guard used by owner status changes: only the restaurant's own owner may change its reservations. */
    public static void requireRestaurantOwner(AuthUser auth, Reservation reservation) {
        if (!reservation.getRestaurant().getOwner().getId().equals(auth.id())) {
            throw new ForbiddenException("You can only manage reservations of your own restaurant");
        }
    }
}
