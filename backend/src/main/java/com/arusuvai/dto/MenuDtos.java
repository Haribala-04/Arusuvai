package com.arusuvai.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

public final class MenuDtos {

    private MenuDtos() {
    }

    public record ItemDto(Long id, Long restaurantId, Long categoryId, String categoryName, String name,
                          String description, String imageUrl, BigDecimal price, boolean available, boolean popular) {
    }

    public record CategoryDto(Long id, String name, List<ItemDto> items) {
    }

    public record CategoryRequest(
            @NotBlank(message = "Category name is required") @Size(max = 80) String name) {
    }

    public record ItemRequest(
            /** Required for admins only; owners always act on their own restaurant. */
            Long restaurantId,
            @NotNull(message = "Category is required") Long categoryId,
            @NotBlank(message = "Item name is required") @Size(max = 120) String name,
            @Size(max = 500) String description,
            @Size(max = 500) String imageUrl,
            @NotNull(message = "Price is required")
            @DecimalMin(value = "0.0", message = "Price cannot be negative")
            @Digits(integer = 8, fraction = 2, message = "Price can have at most 2 decimal places") BigDecimal price,
            Boolean available,
            Boolean popular) {
    }

    public record PopularDish(Long id, String name, String imageUrl, BigDecimal price, String description,
                              String categoryName, Long restaurantId, String restaurantName, String city) {
    }
}
