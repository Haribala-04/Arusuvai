package com.arusuvai.service;

import com.arusuvai.dto.CommonDtos.PageResponse;
import com.arusuvai.dto.DashboardDtos;
import com.arusuvai.dto.ReservationDtos;
import com.arusuvai.entity.Reservation;
import com.arusuvai.entity.ReservationStatus;
import com.arusuvai.entity.Restaurant;
import com.arusuvai.exception.BadRequestException;
import com.arusuvai.exception.ResourceNotFoundException;
import com.arusuvai.repository.DiningTableRepository;
import com.arusuvai.repository.ReservationRepository;
import com.arusuvai.repository.RestaurantRepository;
import com.arusuvai.security.AuthUser;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Service
public class OwnerService {

    private final RestaurantRepository restaurantRepository;
    private final RestaurantService restaurantService;
    private final ReservationRepository reservationRepository;
    private final DiningTableRepository tableRepository;
    private final DtoMapper mapper;
    private final Clock clock;

    public OwnerService(RestaurantRepository restaurantRepository, RestaurantService restaurantService,
                        ReservationRepository reservationRepository, DiningTableRepository tableRepository,
                        DtoMapper mapper, Clock clock) {
        this.restaurantRepository = restaurantRepository;
        this.restaurantService = restaurantService;
        this.reservationRepository = reservationRepository;
        this.tableRepository = tableRepository;
        this.mapper = mapper;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public DashboardDtos.Owner dashboard(AuthUser auth) {
        Restaurant restaurant = restaurantRepository.findByOwnerId(auth.id()).orElse(null);
        if (restaurant == null) {
            return new DashboardDtos.Owner(false, null, 0, 0, 0, 0, 0, 0, List.of(), List.of());
        }
        Long id = restaurant.getId();
        LocalDateTime now = LocalDateTime.now(clock);
        LocalDate today = now.toLocalDate();

        Map<ReservationStatus, Long> byStatus = new EnumMap<>(ReservationStatus.class);
        for (ReservationStatus s : ReservationStatus.values()) {
            byStatus.put(s, 0L);
        }
        for (Object[] row : reservationRepository.countByStatusForRestaurant(id)) {
            byStatus.put((ReservationStatus) row[0], (Long) row[1]);
        }
        List<DashboardDtos.StatusCount> statusCounts = byStatus.entrySet().stream()
                .map(e -> new DashboardDtos.StatusCount(e.getKey().name(), e.getValue())).toList();

        return new DashboardDtos.Owner(
                true,
                restaurantService.detail(restaurant),
                reservationRepository.countByRestaurantId(id),
                byStatus.get(ReservationStatus.PENDING),
                byStatus.get(ReservationStatus.CONFIRMED),
                reservationRepository.countByRestaurantIdAndReservationDate(id, today),
                reservationRepository.countUpcoming(id, ReservationStatus.BLOCKING, today, now.toLocalTime()),
                tableRepository.countByRestaurantId(id),
                statusCounts,
                lastSevenDays(reservationRepository.countPerDayForRestaurant(id, today.minusDays(6), today), today));
    }

    @Transactional(readOnly = true)
    public PageResponse<ReservationDtos.ReservationDto> reservations(AuthUser auth, String status, int page, int size) {
        Restaurant restaurant = restaurantService.requireOwnRestaurant(auth);
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.max(1, Math.min(100, size)),
                Sort.by("reservationDate").descending().and(Sort.by("startTime").descending()));
        Page<Reservation> result;
        if (status == null || status.isBlank() || status.equalsIgnoreCase("ALL")) {
            result = reservationRepository.findByRestaurantId(restaurant.getId(), pageable);
        } else {
            result = reservationRepository.findByRestaurantIdAndStatus(restaurant.getId(), parseStatus(status), pageable);
        }
        return PageResponse.from(result, mapper::toReservation);
    }

    /** Owner approves / rejects pending requests, and completes or cancels confirmed ones. */
    @Transactional
    public ReservationDtos.ReservationDto updateStatus(AuthUser auth, Long reservationId, ReservationStatus newStatus) {
        Reservation reservation = reservationRepository.findById(reservationId)
                .orElseThrow(() -> new ResourceNotFoundException("Reservation not found"));
        if (!reservation.getRestaurant().getOwner().getId().equals(auth.id())) {
            // do not reveal reservations of other restaurants
            throw new ResourceNotFoundException("Reservation not found");
        }
        ReservationService.requireAllowedTransition(reservation.getStatus(), newStatus);
        if (newStatus == ReservationStatus.COMPLETED
                && LocalDateTime.of(reservation.getReservationDate(), reservation.getStartTime())
                .isAfter(LocalDateTime.now(clock))) {
            throw new BadRequestException("A reservation can only be marked completed after its start time");
        }
        reservation.setStatus(newStatus);
        return mapper.toReservation(reservationRepository.save(reservation));
    }

    static ReservationStatus parseStatus(String value) {
        try {
            return ReservationStatus.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Unknown status '" + value + "'");
        }
    }

    /** Fills days without reservations with zero so charts have a continuous 7-day axis. */
    static List<DashboardDtos.DayCount> lastSevenDays(List<Object[]> rows, LocalDate today) {
        Map<LocalDate, Long> counts = new java.util.HashMap<>();
        for (Object[] row : rows) {
            counts.put((LocalDate) row[0], (Long) row[1]);
        }
        List<DashboardDtos.DayCount> out = new ArrayList<>();
        for (int i = 6; i >= 0; i--) {
            LocalDate day = today.minusDays(i);
            out.add(new DashboardDtos.DayCount(day.toString(), counts.getOrDefault(day, 0L)));
        }
        return out;
    }
}
