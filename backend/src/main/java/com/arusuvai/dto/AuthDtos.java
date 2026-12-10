package com.arusuvai.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public final class AuthDtos {

    private AuthDtos() {
    }

    private static final String PASSWORD_RULE = "^(?=.*[A-Za-z])(?=.*\\d).+$";
    private static final String PASSWORD_MESSAGE = "Password must contain at least one letter and one number";
    private static final String PHONE_RULE = "^$|^[0-9+\\-\\s]{7,20}$";
    private static final String PHONE_MESSAGE = "Enter a valid phone number";

    public record RegisterRequest(
            @NotBlank(message = "Full name is required") @Size(max = 100) String fullName,
            @NotBlank(message = "Email is required") @Email(message = "Enter a valid email") @Size(max = 150) String email,
            @NotBlank(message = "Password is required")
            @Size(min = 8, max = 64, message = "Password must be 8 to 64 characters")
            @Pattern(regexp = PASSWORD_RULE, message = PASSWORD_MESSAGE) String password,
            @Pattern(regexp = PHONE_RULE, message = PHONE_MESSAGE) String phone,
            /** CUSTOMER (default) or OWNER. ADMIN accounts cannot be self-registered. */
            String role) {
    }

    public record LoginRequest(
            @NotBlank(message = "Email is required") String email,
            @NotBlank(message = "Password is required") String password) {
    }

    public record UserDto(Long id, String fullName, String email, String phone, String role, boolean active,
                          LocalDateTime createdAt) {
    }

    public record AuthResponse(String token, UserDto user) {
    }

    public record UpdateProfileRequest(
            @NotBlank(message = "Full name is required") @Size(max = 100) String fullName,
            @Pattern(regexp = PHONE_RULE, message = PHONE_MESSAGE) String phone) {
    }

    public record ChangePasswordRequest(
            @NotBlank(message = "Current password is required") String currentPassword,
            @NotBlank(message = "New password is required")
            @Size(min = 8, max = 64, message = "Password must be 8 to 64 characters")
            @Pattern(regexp = PASSWORD_RULE, message = PASSWORD_MESSAGE) String newPassword) {
    }

    /** Used by admins to create customer / owner / admin accounts. */
    public record AdminCreateUserRequest(
            @NotBlank(message = "Full name is required") @Size(max = 100) String fullName,
            @NotBlank(message = "Email is required") @Email(message = "Enter a valid email") @Size(max = 150) String email,
            @NotBlank(message = "Password is required")
            @Size(min = 8, max = 64, message = "Password must be 8 to 64 characters")
            @Pattern(regexp = PASSWORD_RULE, message = PASSWORD_MESSAGE) String password,
            @Pattern(regexp = PHONE_RULE, message = PHONE_MESSAGE) String phone,
            @NotNull(message = "Role is required") String role) {
    }
}
