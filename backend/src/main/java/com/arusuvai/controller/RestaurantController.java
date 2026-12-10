package com.arusuvai.controller;

import com.arusuvai.dto.CommonDtos;
import com.arusuvai.dto.MenuDtos;
import com.arusuvai.dto.ReservationDtos;
import com.arusuvai.dto.RestaurantDtos;
import com.arusuvai.security.AuthUser;
import com.arusuvai.service.AvailabilityService;
import com.arusuvai.service.MenuService;
import com.arusuvai.service.RestaurantService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/restaurants")
public class RestaurantController {

    private final RestaurantService restaurantService;
    private final MenuService menuService;
    private final AvailabilityService availabilityService;

    public RestaurantController(RestaurantService restaurantService, MenuService menuService,
                                AvailabilityService availabilityService) {
        this.restaurantService = restaurantService;
        this.menuService = menuService;
        this.availabilityService = availabilityService;
    }

    /** Public search: name/cuisine (q), manual location, cuisine, price range, sorting, pagination. */
    @GetMapping
    public CommonDtos.PageResponse<RestaurantDtos.Summary> search(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String location,
            @RequestParam(required = false) String cuisine,
            @RequestParam(required = false) Integer minPrice,
            @RequestParam(required = false) Integer maxPrice,
            @RequestParam(defaultValue = "rating") String sort,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "9") int size) {
        return restaurantService.search(q, location, cuisine, minPrice, maxPrice, sort, page, size);
    }

    @GetMapping("/filters")
    public RestaurantDtos.Filters filters() {
        return restaurantService.filters();
    }

    @GetMapping("/{id}")
    public RestaurantDtos.Detail get(@PathVariable Long id) {
        return restaurantService.getPublicDetail(id);
    }

    @GetMapping("/{id}/menu")
    public List<MenuDtos.CategoryDto> menu(@PathVariable Long id) {
        return menuService.publicMenu(id);
    }

    @GetMapping("/{id}/availability")
    public ReservationDtos.Availability availability(
            @PathVariable Long id,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam int guests) {
        return availabilityService.getAvailability(id, date, guests);
    }

    @PostMapping
    public ResponseEntity<RestaurantDtos.Detail> create(@AuthenticationPrincipal AuthUser auth,
                                                        @Valid @RequestBody RestaurantDtos.Request request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(restaurantService.create(auth, request));
    }

    @PutMapping("/{id}")
    public RestaurantDtos.Detail update(@AuthenticationPrincipal AuthUser auth, @PathVariable Long id,
                                        @Valid @RequestBody RestaurantDtos.Request request) {
        return restaurantService.update(auth, id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        restaurantService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
