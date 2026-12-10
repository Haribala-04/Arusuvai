package com.arusuvai.service;

import com.arusuvai.config.AppProperties;
import com.arusuvai.dto.AuthDtos;
import com.arusuvai.dto.MenuDtos;
import com.arusuvai.dto.ReservationDtos;
import com.arusuvai.dto.RestaurantDtos;
import com.arusuvai.entity.DiningTable;
import com.arusuvai.entity.MenuItem;
import com.arusuvai.entity.Reservation;
import com.arusuvai.entity.Restaurant;
import com.arusuvai.entity.RestaurantImage;
import com.arusuvai.entity.RestaurantOpeningHour;
import com.arusuvai.entity.User;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/** Converts entities to API DTOs, so entities (and password hashes) are never exposed directly. */
@Component
public class DtoMapper {

    private static final DateTimeFormatter CLOCK_FORMAT = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH);

    private final Clock clock;
    private final AppProperties props;

    public DtoMapper(Clock clock, AppProperties props) {
        this.clock = clock;
        this.props = props;
    }

    // ------------------------------------------------------------------ users

    public AuthDtos.UserDto toUser(User u) {
        return new AuthDtos.UserDto(u.getId(), u.getFullName(), u.getEmail(), u.getPhone(),
                u.getRole().getName().shortName(), u.isActive(), u.getCreatedAt());
    }

    // ------------------------------------------------------------------ restaurant parts

    public ReservationDtos.TableDto toTable(DiningTable t) {
        return new ReservationDtos.TableDto(t.getId(), t.getLabel(), t.getCapacity(), t.isActive());
    }

    public RestaurantDtos.ImageDto toImage(RestaurantImage i) {
        return new RestaurantDtos.ImageDto(i.getId(), i.getUrl(), i.isPrimaryImage());
    }

    public RestaurantDtos.OpeningHourDto toHour(RestaurantOpeningHour h) {
        return new RestaurantDtos.OpeningHourDto(h.getDayOfWeek(), h.getOpenTime(), h.getCloseTime(), h.isClosed());
    }

    public List<String> splitFacilities(String facilities) {
        if (facilities == null || facilities.isBlank()) {
            return List.of();
        }
        return Arrays.stream(facilities.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
    }

    public String joinFacilities(List<String> facilities) {
        if (facilities == null) {
            return null;
        }
        String joined = facilities.stream()
                .filter(s -> s != null)
                .map(String::trim)
                .map(s -> s.replace(",", " "))
                .filter(s -> !s.isEmpty())
                .distinct()
                .collect(Collectors.joining(","));
        return joined.isEmpty() ? null : joined;
    }

    // ------------------------------------------------------------------ opening hours

    /** "11:00 AM - 10:30 PM", "Closed today" or "Hours not set". */
    public String todayHours(List<RestaurantOpeningHour> hours) {
        DayOfWeek today = LocalDateTime.now(clock).getDayOfWeek();
        return hours.stream()
                .filter(h -> h.getDayOfWeek() == today)
                .findFirst()
                .map(h -> {
                    if (h.isClosed() || h.getOpenTime() == null || h.getCloseTime() == null) {
                        return "Closed today";
                    }
                    return h.getOpenTime().format(CLOCK_FORMAT) + " - " + h.getCloseTime().format(CLOCK_FORMAT);
                })
                .orElse("Hours not set");
    }

    public boolean openNow(List<RestaurantOpeningHour> hours) {
        LocalDateTime now = LocalDateTime.now(clock);
        LocalTime time = now.toLocalTime();
        return hours.stream()
                .filter(h -> h.getDayOfWeek() == now.getDayOfWeek())
                .anyMatch(h -> !h.isClosed() && h.getOpenTime() != null && h.getCloseTime() != null
                        && !time.isBefore(h.getOpenTime()) && time.isBefore(h.getCloseTime()));
    }

    // ------------------------------------------------------------------ restaurants

    public RestaurantDtos.Summary toSummary(Restaurant r, String imageUrl, List<RestaurantOpeningHour> hours) {
        String description = r.getDescription();
        if (description != null && description.length() > 140) {
            description = description.substring(0, 137).trim() + "...";
        }
        return new RestaurantDtos.Summary(r.getId(), r.getName(), r.getCity(), r.getCuisine(), r.getPriceLevel(),
                r.getRating(), imageUrl, todayHours(hours), openNow(hours), r.isActive(), description);
    }

    public RestaurantDtos.Detail toDetail(Restaurant r, List<RestaurantImage> images, List<RestaurantOpeningHour> hours) {
        List<RestaurantDtos.ImageDto> imageDtos = images.stream().map(this::toImage).toList();
        List<RestaurantDtos.OpeningHourDto> hourDtos = hours.stream()
                .sorted(Comparator.comparing(RestaurantOpeningHour::getDayOfWeek))
                .map(this::toHour)
                .toList();
        return new RestaurantDtos.Detail(r.getId(), r.getName(), r.getDescription(), r.getAddress(), r.getCity(),
                r.getCuisine(), r.getPriceLevel(), r.getRating(), r.getPhone(), r.getEmail(),
                splitFacilities(r.getFacilities()), r.isActive(), r.getReservationDurationMinutes(),
                r.getSlotIntervalMinutes(), todayHours(hours), openNow(hours), imageDtos, hourDtos);
    }

    // ------------------------------------------------------------------ menu

    public MenuDtos.ItemDto toItem(MenuItem m) {
        return new MenuDtos.ItemDto(m.getId(), m.getRestaurant().getId(), m.getCategory().getId(),
                m.getCategory().getName(), m.getName(), m.getDescription(), m.getImageUrl(), m.getPrice(),
                m.isAvailable(), m.isPopular());
    }

    public MenuDtos.PopularDish toPopularDish(MenuItem m) {
        return new MenuDtos.PopularDish(m.getId(), m.getName(), m.getImageUrl(), m.getPrice(), m.getDescription(),
                m.getCategory().getName(), m.getRestaurant().getId(), m.getRestaurant().getName(),
                m.getRestaurant().getCity());
    }

    // ------------------------------------------------------------------ reservations

    public ReservationDtos.ReservationDto toReservation(Reservation r) {
        User customer = r.getCustomer();
        Restaurant restaurant = r.getRestaurant();
        DiningTable table = r.getDiningTable();
        return new ReservationDtos.ReservationDto(
                r.getId(),
                customer.getId(), customer.getFullName(), customer.getPhone(),
                restaurant.getId(), restaurant.getName(), restaurant.getCity(), restaurant.getAddress(),
                table.getId(), table.getLabel(), table.getCapacity(),
                r.getReservationDate(), r.getStartTime(), r.getEndTime(),
                r.getGuests(), r.getStatus(), r.getSpecialRequest(), r.getCreatedAt(), canCancel(r));
    }

    /** A customer may cancel a live reservation until the configured cut-off before it starts. */
    public boolean canCancel(Reservation r) {
        if (!r.getStatus().isBlocking()) {
            return false;
        }
        LocalDateTime start = LocalDateTime.of(r.getReservationDate(), r.getStartTime());
        LocalDateTime deadline = LocalDateTime.now(clock).plusHours(props.getReservation().getCancelCutoffHours());
        return start.isAfter(deadline);
    }
}
