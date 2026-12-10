package com.arusuvai.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;

public final class RestaurantDtos {

    private RestaurantDtos() {
    }

    /** Card shown in lists and on the homepage. */
    public record Summary(Long id, String name, String city, String cuisine, int priceLevel, double rating,
                          String imageUrl, String todayHours, boolean openNow, boolean active, String description) {
    }

    public record ImageDto(Long id, String url, boolean primary) {
    }

    public record OpeningHourDto(
            @NotNull(message = "Day of week is required") DayOfWeek dayOfWeek,
            @JsonFormat(pattern = "HH:mm") LocalTime openTime,
            @JsonFormat(pattern = "HH:mm") LocalTime closeTime,
            boolean closed) {
    }

    public record Detail(Long id, String name, String description, String address, String city, String cuisine,
                         int priceLevel, double rating, String phone, String email, List<String> facilities,
                         boolean active, int reservationDurationMinutes, int slotIntervalMinutes,
                         String todayHours, boolean openNow,
                         List<ImageDto> images, List<OpeningHourDto> openingHours) {
    }

    public record Request(
            @NotBlank(message = "Restaurant name is required") @Size(max = 150) String name,
            @Size(max = 2000, message = "Description can be at most 2000 characters") String description,
            @NotBlank(message = "Address is required") @Size(max = 255) String address,
            @NotBlank(message = "City / locality is required") @Size(max = 100) String city,
            @NotBlank(message = "Cuisine is required") @Size(max = 100) String cuisine,
            @Min(value = 1, message = "Price level must be between 1 and 4")
            @Max(value = 4, message = "Price level must be between 1 and 4") int priceLevel,
            @Pattern(regexp = "^$|^[0-9+\\-\\s]{7,20}$", message = "Enter a valid phone number") String phone,
            @Email(message = "Enter a valid email") @Size(max = 150) String email,
            List<@Size(max = 40) String> facilities,
            @Min(value = 30, message = "Reservation duration must be at least 30 minutes")
            @Max(value = 240, message = "Reservation duration can be at most 240 minutes") Integer reservationDurationMinutes,
            @Min(value = 15, message = "Slot interval must be at least 15 minutes")
            @Max(value = 240, message = "Slot interval can be at most 240 minutes") Integer slotIntervalMinutes,
            /** Admin only - ignored for owners. */
            @DecimalMin("0.0") @DecimalMax("5.0") Double rating,
            /** Admin only - the owner account the restaurant belongs to. */
            Long ownerId) {
    }

    public record ImageRequest(@NotBlank(message = "Image URL is required") @Size(max = 500) String url,
                               Boolean primary) {
    }

    public record HoursRequest(@NotEmpty(message = "Opening hours are required") @Valid List<OpeningHourDto> hours) {
    }

    public record AdminRow(Long id, String name, String city, String cuisine, int priceLevel, double rating,
                           boolean active, String ownerName, String ownerEmail, long tableCount,
                           long reservationCount) {
    }

    public record CuisineCount(String name, long count) {
    }

    public record Filters(List<String> cuisines, List<String> cities) {
    }

    public record HomeResponse(List<Summary> featured, List<MenuDtos.PopularDish> popularDishes,
                               List<CuisineCount> cuisines, long totalRestaurants) {
    }
}
