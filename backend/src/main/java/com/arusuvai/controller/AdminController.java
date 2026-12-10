package com.arusuvai.controller;

import com.arusuvai.dto.AuthDtos;
import com.arusuvai.dto.CommonDtos;
import com.arusuvai.dto.DashboardDtos;
import com.arusuvai.dto.ReservationDtos;
import com.arusuvai.dto.RestaurantDtos;
import com.arusuvai.security.AuthUser;
import com.arusuvai.service.AdminService;
import com.arusuvai.service.RestaurantService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Everything under /api/admin/** requires ROLE_ADMIN. */
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AdminService adminService;
    private final RestaurantService restaurantService;

    public AdminController(AdminService adminService, RestaurantService restaurantService) {
        this.adminService = adminService;
        this.restaurantService = restaurantService;
    }

    @GetMapping("/dashboard")
    public DashboardDtos.Admin dashboard() {
        return adminService.dashboard();
    }

    // ------------------------------------------------------------------ users

    @GetMapping("/users")
    public CommonDtos.PageResponse<AuthDtos.UserDto> users(
            @RequestParam(required = false) String role,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return adminService.users(role, q, page, size);
    }

    @PostMapping("/users")
    public ResponseEntity<AuthDtos.UserDto> createUser(@Valid @RequestBody AuthDtos.AdminCreateUserRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(adminService.createUser(request));
    }

    @PutMapping("/users/{id}/active")
    public AuthDtos.UserDto setUserActive(@AuthenticationPrincipal AuthUser admin, @PathVariable Long id,
                                          @Valid @RequestBody CommonDtos.ActiveRequest request) {
        return adminService.setUserActive(admin, id, request.active());
    }

    @GetMapping("/owners/available")
    public List<AuthDtos.UserDto> ownersWithoutRestaurant() {
        return adminService.ownersWithoutRestaurant();
    }

    // ------------------------------------------------------------------ restaurants

    @GetMapping("/restaurants")
    public CommonDtos.PageResponse<RestaurantDtos.AdminRow> restaurants(
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return restaurantService.adminList(q, page, size);
    }

    @GetMapping("/restaurants/{id}")
    public RestaurantDtos.Detail restaurant(@PathVariable Long id) {
        return restaurantService.getAnyDetail(id);
    }

    @PutMapping("/restaurants/{id}/active")
    public RestaurantDtos.AdminRow setRestaurantActive(@PathVariable Long id,
                                                       @Valid @RequestBody CommonDtos.ActiveRequest request) {
        return restaurantService.setActive(id, request.active());
    }

    // ------------------------------------------------------------------ reservations & messages

    @GetMapping("/reservations")
    public CommonDtos.PageResponse<ReservationDtos.ReservationDto> reservations(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return adminService.reservations(status, page, size);
    }

    @GetMapping("/messages")
    public CommonDtos.PageResponse<CommonDtos.ContactMessageDto> messages(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return adminService.messages(page, size);
    }
}
