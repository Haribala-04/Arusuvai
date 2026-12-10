package com.arusuvai.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.data.domain.Page;

import java.time.LocalDateTime;
import java.util.List;
import java.util.function.Function;

public final class CommonDtos {

    private CommonDtos() {
    }

    public record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages) {
        public static <E, T> PageResponse<T> from(Page<E> page, Function<E, T> mapper) {
            return new PageResponse<>(
                    page.getContent().stream().map(mapper).toList(),
                    page.getNumber(), page.getSize(), page.getTotalElements(), page.getTotalPages());
        }
    }

    public record MessageResponse(String message) {
    }

    public record ActiveRequest(@NotNull(message = "active is required") Boolean active) {
    }

    public record UrlResponse(String url) {
    }

    public record ContactRequest(
            @NotBlank(message = "Name is required") @Size(max = 100) String name,
            @NotBlank(message = "Email is required") @Email(message = "Enter a valid email") @Size(max = 150) String email,
            @NotBlank(message = "Message is required") @Size(min = 10, max = 2000,
                    message = "Message must be between 10 and 2000 characters") String message) {
    }

    public record ContactMessageDto(Long id, String name, String email, String message, LocalDateTime createdAt) {
    }
}
