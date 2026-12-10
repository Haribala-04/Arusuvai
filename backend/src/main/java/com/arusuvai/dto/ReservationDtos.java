package com.arusuvai.dto;

import com.arusuvai.entity.ReservationStatus;
import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

public final class ReservationDtos {

    private ReservationDtos() {
    }

    public record TableDto(Long id, String label, int capacity, boolean active) {
    }

    public record TableRequest(
            @NotBlank(message = "Table name is required") @Size(max = 30) String label,
            @Min(value = 1, message = "Capacity must be at least 1")
            @Max(value = 50, message = "Capacity can be at most 50") int capacity,
            Boolean active) {
    }

    /** One bookable time slot with the tables that are still free (and big enough) for it. */
    public record Slot(
            @JsonFormat(pattern = "HH:mm") LocalTime time,
            @JsonFormat(pattern = "HH:mm") LocalTime endTime,
            int availableCount,
            List<TableDto> tables) {
    }

    public record Availability(LocalDate date, int guests, boolean open, String message, int durationMinutes,
                               List<Slot> slots) {
    }

    public record CreateRequest(
            @NotNull(message = "Restaurant is required") Long restaurantId,
            @NotNull(message = "Table is required") Long tableId,
            @NotNull(message = "Date is required") LocalDate date,
            @NotNull(message = "Time is required") @JsonFormat(pattern = "HH:mm") LocalTime time,
            @Min(value = 1, message = "At least 1 guest is required") int guests,
            @Size(max = 300, message = "Special request can be at most 300 characters") String specialRequest) {
    }

    public record StatusRequest(@NotNull(message = "Status is required") ReservationStatus status) {
    }

    public record ReservationDto(
            Long id,
            Long customerId, String customerName, String customerPhone,
            Long restaurantId, String restaurantName, String restaurantCity, String restaurantAddress,
            Long tableId, String tableLabel, int tableCapacity,
            LocalDate reservationDate,
            @JsonFormat(pattern = "HH:mm") LocalTime startTime,
            @JsonFormat(pattern = "HH:mm") LocalTime endTime,
            int guests, ReservationStatus status, String specialRequest,
            LocalDateTime createdAt, boolean canCancel) {
    }
}
